package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.devices.TileLamp;
import thaumcraft.common.tiles.devices.TileLampArcane;

/** Port of 1.12.2 BlockLamp: stands on, or hangs from, the block that it faces. */
public class BlockLamp extends BlockDevice {
    private static final VoxelShape SHAPE = Block.box(4, 2, 4, 12, 14, 12);

    private final MapCodec<BlockLamp> codec = MapCodec.unit(() -> this);
    private final BiFunction<BlockPos, BlockState, TileLamp> tile;

    public BlockLamp(BiFunction<BlockPos, BlockState, TileLamp> tile, Properties properties) {
        super(Direction.DOWN, properties);
        this.tile = tile;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return this.codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.tile.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (l, p, s, lamp) -> ((TileLamp) lamp).tick((ServerLevel) l);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite()).setValue(ENABLED, false);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        if (level.isEmptyBlock(pos.relative(state.getValue(FACING)))) {
            dropResources(state, level, pos);
            level.removeBlock(pos, false);
            return;
        }
        BlockEntity lamp = level.getBlockEntity(pos);
        if (lamp instanceof TileLampArcane arcane && state.getValue(ENABLED) && level.hasNeighborSignal(pos)) {
            arcane.removeLights();
        }
        if (!(lamp instanceof TileLamp tileLamp) || tileLamp.isFuelled()) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        }
    }
}
