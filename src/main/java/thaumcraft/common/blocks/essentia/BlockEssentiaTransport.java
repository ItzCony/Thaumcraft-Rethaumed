package thaumcraft.common.blocks.essentia;

import com.mojang.serialization.MapCodec;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.essentia.TileEssentiaTransfuser;

/** Port of 1.12.2 BlockEssentiaTransport: the two transfusers. They face away from the block they sit on. */
public class BlockEssentiaTransport extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private final MapCodec<BlockEssentiaTransport> codec = MapCodec.unit(() -> this);
    private final BiFunction<BlockPos, BlockState, TileEssentiaTransfuser> tile;

    public BlockEssentiaTransport(BiFunction<BlockPos, BlockState, TileEssentiaTransfuser> tile, Properties properties) {
        super(properties);
        this.tile = tile;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return this.codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.tile.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (l, p, s, blockEntity) -> ((TileEssentiaTransfuser) blockEntity).serverTick();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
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
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(4, 0, 4, 12, 8, 12);
            case DOWN -> Block.box(4, 8, 4, 12, 16, 12);
            case NORTH -> Block.box(4, 4, 8, 12, 12, 16);
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 8);
            case WEST -> Block.box(8, 4, 4, 16, 12, 12);
            case EAST -> Block.box(0, 4, 4, 8, 12, 12);
        };
    }
}
