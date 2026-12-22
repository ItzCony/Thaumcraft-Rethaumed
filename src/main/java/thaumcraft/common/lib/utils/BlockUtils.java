package thaumcraft.common.lib.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;

public final class BlockUtils {
    /** 1.12 EnumFacing.getDirectionFromEntityLiving: the side turned to whoever places the block. */
    public static Direction directionFromEntity(BlockPos pos, LivingEntity placer) {
        if (Math.abs(placer.getX() - (pos.getX() + 0.5)) < 2.0 && Math.abs(placer.getZ() - (pos.getZ() + 0.5)) < 2.0) {
            if (placer.getEyeY() - pos.getY() > 2.0) {
                return Direction.UP;
            }
            if (pos.getY() - placer.getEyeY() > 0.0) {
                return Direction.DOWN;
            }
        }
        return placer.getDirection().getOpposite();
    }

    private BlockUtils() {}
}
