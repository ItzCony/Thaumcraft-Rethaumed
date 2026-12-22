package thaumcraft.common.blocks.essentia;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.items.casters.ItemCaster;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;
import thaumcraft.common.tiles.essentia.TileTubeFilter;
import thaumcraft.common.tiles.essentia.TileTubeValve;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 BlockTube for all six kinds of tube. 1.12 looked at the neighbours each time it drew a tube; here the
 * connections are kept in the block state and {@link #refresh} is called when a block entity opens or closes a side.
 */
public class BlockTube extends BaseEntityBlock {
    public static final Map<Direction, BooleanProperty> CONNECTIONS = PipeBlock.PROPERTY_BY_DIRECTION;

    private final MapCodec<BlockTube> codec = MapCodec.unit(() -> this);
    private final BiFunction<BlockPos, BlockState, TileTube> tile;

    public BlockTube(BiFunction<BlockPos, BlockState, TileTube> tile, Properties properties) {
        super(properties);
        this.tile = tile;
        BlockState state = this.stateDefinition.any();
        for (BooleanProperty side : CONNECTIONS.values()) {
            state = state.setValue(side, false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return this.codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        CONNECTIONS.values().forEach(builder::add);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.tile.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, blockEntity) -> ((TileTube) blockEntity).update();
    }

    // ---------------------------------------------------------------- connections

    private static BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        IEssentiaTransport tube = level.getBlockEntity(pos) instanceof IEssentiaTransport transport ? transport : null;
        for (Direction dir : Direction.values()) {
            // a tube that is just being placed has no block entity yet and is open on all sides
            state = state.setValue(CONNECTIONS.get(dir),
                    (tube == null || tube.isConnectable(dir)) && IEssentiaTransport.connectable(level, pos, dir) != null);
        }
        return state;
    }

    /** Connects this block and its neighbours again, those that are tubes. */
    public static void refresh(Level level, BlockPos pos) {
        refreshOne(level, pos);
        for (Direction dir : Direction.values()) {
            refreshOne(level, pos.relative(dir));
        }
    }

    private static void refreshOne(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!level.isClientSide() && state.getBlock() instanceof BlockTube) {
            level.setBlock(pos, connect(state, level, pos), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        return connect(state, level, pos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by != null && level.getBlockEntity(pos) instanceof TileTube tube) {
            tube.facing = BlockUtils.directionFromEntity(pos, by);
            tube.sync();
            refresh(level, pos);
        }
    }

    // ---------------------------------------------------------------- shape

    /** 1.12 getBoundingBox: a single box that reaches out to every connection. */
    public static AABB box(BlockState state) {
        return new AABB(
                state.getValue(PipeBlock.WEST) ? 0.0 : 0.3125, state.getValue(PipeBlock.DOWN) ? 0.0 : 0.3125, state.getValue(PipeBlock.NORTH) ? 0.0 : 0.3125,
                state.getValue(PipeBlock.EAST) ? 1.0 : 0.6875, state.getValue(PipeBlock.UP) ? 1.0 : 0.6875, state.getValue(PipeBlock.SOUTH) ? 1.0 : 0.6875);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.create(box(state));
    }

    /** What a click can hit, closed arms too, so that they can be opened again. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof TileTube tube)) {
            return Shapes.create(box(state));
        }
        VoxelShape shape = Shapes.empty();
        for (int i = 0; i <= TileTube.CORE; i++) {
            AABB part = tube.part(i);
            if (part != null) {
                shape = Shapes.or(shape, Shapes.create(part));
            }
        }
        return shape;
    }

    // ---------------------------------------------------------------- clicks

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof TileTubeValve valve) {
            if (stack.getItem() instanceof ItemCaster || stack.getItem() instanceof ItemResonator || stack.is(this.asItem())) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                valve.toggleFlow();
            }
            return InteractionResult.SUCCESS;
        }
        if (tile instanceof TileTubeFilter filter) {
            boolean clear = player.isShiftKeyDown() && filter.aspectFilter != null;
            if (!clear && (filter.aspectFilter != null || !(stack.getItem() instanceof IEssentiaContainerItem))) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            AspectList aspects = clear ? null : ((IEssentiaContainerItem) stack.getItem()).getAspects(stack);
            if (clear || aspects != null) {
                level.playLocalSound(pos, ModSounds.KEY.get(), SoundSource.BLOCKS, 1.0F, 1.0F, false);
                if (!level.isClientSide()) {
                    filter.aspectFilter = clear ? null : aspects.getAspects()[0];
                    filter.sync();
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    // ---------------------------------------------------------------- comparator

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TileTubeBuffer buffer ? buffer.comparatorSignal() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
