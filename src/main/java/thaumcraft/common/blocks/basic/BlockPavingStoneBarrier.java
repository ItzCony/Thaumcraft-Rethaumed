package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.misc.TileBarrierStone;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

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

    /** Purple when redstone switches it off, red below a stone that is, else a rune in front of the first creature it holds back. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.hasNeighborSignal(pos)) {
            for (int a = 0; a < 4; a++) {
                FXDispatcher.INSTANCE.blockRunes(pos.getX(), pos.getY() + 0.7F, pos.getZ(), 0.2F + random.nextFloat() * 0.4F,
                        random.nextFloat() * 0.3F, 0.8F + random.nextFloat() * 0.2F, 20, -0.02F);
            }
            return;
        }
        // another barrier stone on top of this one, with its barrier switched off
        if (level.getBlockState(pos.above()).is(this) && level.hasNeighborSignal(pos.above())
                && level.getBlockState(pos.above(2)).is(ModBlocks.BARRIER.get())) {
            for (int a = 0; a < 6; a++) {
                FXDispatcher.INSTANCE.blockRunes(pos.getX(), pos.getY() + 0.7F, pos.getZ(), 0.9F + random.nextFloat() * 0.1F,
                        random.nextFloat() * 0.3F, random.nextFloat() * 0.3F, 24, -0.02F);
            }
            return;
        }
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(1.0), e -> !(e instanceof Player))) {
            FXDispatcher.INSTANCE.blockRunes(pos.getX(), pos.getY() + 0.6F + random.nextFloat() * Math.max(0.8F, entity.getEyeHeight()), pos.getZ(),
                    0.6F + random.nextFloat() * 0.4F, 0.0F, 0.3F + random.nextFloat() * 0.7F, 20, 0.0F);
            break;
        }
    }
}
