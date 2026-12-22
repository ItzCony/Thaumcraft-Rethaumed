package thaumcraft.common.blocks.crafting;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.blocks.devices.BlockSwitched;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.tiles.crafting.TilePatternCrafter;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockPatternCrafter: its lever chooses one of ten patterns. */
public class BlockPatternCrafter extends BlockSwitched {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final MapCodec<BlockPatternCrafter> CODEC = simpleCodec(BlockPatternCrafter::new);
    private static final Map<Direction, VoxelShape> LEVER = Shapes.rotateHorizontal(Block.box(6, 2, 12, 10, 6, 14));

    public BlockPatternCrafter(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    /** The pattern is on the side opposite to the facing. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** 1.12 isSideSolid: nothing can hang on it. */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TilePatternCrafter(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.PATTERN_CRAFTER.get(),
                level.isClientSide() ? TilePatternCrafter::clientTick : TilePatternCrafter::serverTick);
    }

    private static boolean isOnLever(BlockState state, BlockPos pos, Player player) {
        return BlockUtils.isLookingAt(LEVER.get(state.getValue(FACING)).bounds().move(pos), player);
    }

    /** The outline. */
    public static AABB pointedAt(BlockState state, BlockPos pos, Player player) {
        return isOnLever(state, pos, player) ? LEVER.get(state.getValue(FACING)).bounds() : Shapes.block().bounds();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isOnLever(state, pos, player) || !(level.getBlockEntity(pos) instanceof TilePatternCrafter crafter)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            crafter.cycle();
            level.playSound(null, pos, ModSounds.KEY.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
