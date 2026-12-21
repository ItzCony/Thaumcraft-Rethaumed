package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import thaumcraft.common.tiles.misc.TileBarrierStone;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockPavingStone (barrier variant): owns a {@link TileBarrierStone} that keeps mobs out. */
public class BlockPavingStoneBarrier extends BlockPavingStone implements EntityBlock {
    public BlockPavingStoneBarrier(Properties properties) {
        super(false, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileBarrierStone(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.BARRIER_STONE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<TileBarrierStone>) TileBarrierStone::serverTick;
    }
}
