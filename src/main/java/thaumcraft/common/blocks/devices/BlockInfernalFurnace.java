package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.devices.TileInfernalFurnace;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 BlockInfernalFurnace: the pool in the middle of the structure, which draws all of it.
 * It spits its products out at the side opposite to where it faces.
 */
public class BlockInfernalFurnace extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final MapCodec<BlockInfernalFurnace> CODEC = simpleCodec(BlockInfernalFurnace::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);
    private static final double PULL = 1.0E-4F;
    /** The furnace is falling apart, so its parts need not start that again. */
    private static boolean ignore;

    public BlockInfernalFurnace(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileInfernalFurnace(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.INFERNAL_FURNACE.get(), TileInfernalFurnace::tick);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        destroyFurnace(level, pos, state);
    }

    /** Turns what is left of the structure back into its blocks. */
    public static void destroyFurnace(ServerLevel level, BlockPos pos, BlockState state) {
        if (ignore) {
            return;
        }
        ignore = true;
        try {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockState part = level.getBlockState(p);
                if (part.is(ModBlocks.PLACEHOLDER_BRICK.get())) {
                    level.setBlockAndUpdate(p, Blocks.NETHER_BRICKS.defaultBlockState());
                } else if (part.is(ModBlocks.PLACEHOLDER_OBSIDIAN.get())) {
                    level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
                }
            }
            BlockPos front = pos.relative(state.getValue(FACING).getOpposite());
            if (level.isEmptyBlock(front)) {
                level.setBlockAndUpdate(front, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, front));
            }
            level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        } finally {
            ignore = false;
        }
    }

    /** Draws everything to the middle; there items are melted and creatures burn. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier,
            boolean isPrecise) {
        double x = pull(entity.getX() - pos.getX());
        double z = pull(entity.getZ() - pos.getZ());
        entity.setDeltaMovement(entity.getDeltaMovement().add(x, 0.0, z));
        if (!(level instanceof ServerLevel server) || entity.tickCount % 10 != 0) {
            return;
        }
        if (entity instanceof ItemEntity item) {
            item.setDeltaMovement(item.getDeltaMovement().x, 0.025F, item.getDeltaMovement().z);
            if (item.onGround() && level.getBlockEntity(pos) instanceof TileInfernalFurnace furnace) {
                item.setItem(furnace.addItemsToInventory(item.getItem()));
            }
        } else if (entity instanceof LivingEntity && !entity.fireImmune()) {
            entity.hurtServer(server, level.damageSources().lava(), 3.0F);
            entity.igniteForSeconds(10.0F);
        }
    }

    private static double pull(double at) {
        return at < 0.3F ? PULL : at > 0.7F ? -PULL : 0.0;
    }
}
