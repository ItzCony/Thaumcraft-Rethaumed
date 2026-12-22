package thaumcraft.common.entities.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** How the wisp, the firebat and the taint swarm of 1.12.2 fly: towards a point, as fast however far it is. */
public final class Flight {
    public static void towards(Mob mob, Vec3 to, double haste) {
        Vec3 way = to.subtract(mob.position());
        Vec3 motion = mob.getDeltaMovement();
        motion = motion.add((Math.signum(way.x) * 0.5 - motion.x) * haste, (Math.signum(way.y) * 0.7 - motion.y) * 0.1,
                (Math.signum(way.z) * 0.5 - motion.z) * haste);
        mob.setDeltaMovement(motion);
        mob.setYRot((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F);
    }

    public static void towards(Mob mob, BlockPos to, double haste) {
        towards(mob, new Vec3(to.getX() + 0.5, to.getY() + 0.1, to.getZ() + 0.5), haste);
    }

    /** Somewhere near, to fly to when there is nobody to attack. */
    public static BlockPos somewhere(Mob mob) {
        RandomSource random = mob.getRandom();
        return mob.blockPosition().offset(random.nextInt(7) - random.nextInt(7), random.nextInt(6) - 2, random.nextInt(7) - random.nextInt(7));
    }

    private Flight() {}
}
