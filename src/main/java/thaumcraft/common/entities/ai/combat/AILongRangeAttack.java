package thaumcraft.common.entities.ai.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;

/** Port of 1.12.2 AILongRangeAttack: shoots only at who is not too close. */
public class AILongRangeAttack<T extends Mob & RangedAttackMob> extends RangedAttackGoal {
    private final T mob;
    private final double min;

    public AILongRangeAttack(T mob, double min, double speed, int intervalMin, int intervalMax, float range) {
        super(mob, speed, intervalMin, intervalMax, range);
        this.mob = mob;
        this.min = min;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return false;
        }
        if (!target.isAlive()) {
            this.mob.setTarget(null);
            return false;
        }
        return this.mob.distanceToSqr(target) >= this.min * this.min && super.canUse();
    }
}
