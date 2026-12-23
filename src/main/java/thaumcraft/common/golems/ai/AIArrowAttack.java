package thaumcraft.common.golems.ai;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;

/** Port of 1.12.2 AIArrowAttack: unlike vanilla it comes closer until it has seen the target for a second. */
public class AIArrowAttack extends Goal {
    private final Mob mob;
    private final RangedAttackMob shooter;
    private final double speed;
    private final int intervalMin;
    private final int intervalMax;
    private final float radius;
    private int attackTime = -1;
    private int seeTime;

    public <T extends Mob & RangedAttackMob> AIArrowAttack(T shooter, double speed, int intervalMin, int intervalMax, float radius) {
        this.mob = shooter;
        this.shooter = shooter;
        this.speed = speed;
        this.intervalMin = intervalMin;
        this.intervalMax = intervalMax;
        this.radius = radius;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.getTarget() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse() || !this.mob.getNavigation().isDone();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        this.seeTime = 0;
        this.attackTime = -1;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return;
        }
        double distance = this.mob.distanceToSqr(target);
        boolean sees = this.mob.getSensing().hasLineOfSight(target);
        this.seeTime = sees ? this.seeTime + 1 : 0;
        if (distance <= this.radius * this.radius && this.seeTime >= 20) {
            this.mob.getNavigation().stop();
        } else {
            this.mob.getNavigation().moveTo(target, this.speed);
        }
        this.mob.getLookControl().setLookAt(target, 10.0F, 30.0F);
        float far = (float) Math.sqrt(distance) / this.radius;
        if (--this.attackTime == 0) {
            if (distance > this.radius * this.radius || !sees) {
                return;
            }
            this.shooter.performRangedAttack(target, Mth.clamp(far, 0.1F, 1.0F));
            this.attackTime = Mth.floor(far * (this.intervalMax - this.intervalMin) + this.intervalMin);
        } else if (this.attackTime < 0) {
            this.attackTime = Mth.floor(far * (this.intervalMax - this.intervalMin) + this.intervalMin);
        }
    }
}
