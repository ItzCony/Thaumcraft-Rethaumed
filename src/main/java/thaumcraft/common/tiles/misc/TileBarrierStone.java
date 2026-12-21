package thaumcraft.common.tiles.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 TileBarrierStone. Unless powered by redstone it shoves airborne non-player mobs back out of the
 * 1x3 column above it, and keeps two invisible {@link thaumcraft.common.blocks.misc.BlockBarrier} blocks above it.
 */
public class TileBarrierStone extends BlockEntity {
    private int count;

    public TileBarrierStone(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BARRIER_STONE.get(), pos, state);
    }

    public boolean gettingPower() {
        return level != null && level.getBestNeighborSignal(worldPosition) > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileBarrierStone tile) {
        if (tile.count == 0) {
            tile.count = level.getRandom().nextInt(100);
        }
        if (tile.count % 5 == 0 && !tile.gettingPower()) {
            AABB area = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 3, pos.getZ() + 1).inflate(0.1);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (!e.onGround() && !(e instanceof Player)) {
                    float yaw = (e.getYRot() + 180.0F) * Mth.DEG_TO_RAD;
                    e.push(-Mth.sin(yaw) * 0.2F, -0.1, Mth.cos(yaw) * 0.2F);
                }
            }
        }
        if (++tile.count % 100 == 0) {
            BlockState barrier = ModBlocks.BARRIER.get().defaultBlockState();
            for (int up = 1; up <= 2; up++) {
                BlockPos p = pos.above(up);
                if (level.getBlockState(p) != barrier && level.isEmptyBlock(p)) {
                    level.setBlock(p, barrier, 3);
                }
            }
        }
    }
}
