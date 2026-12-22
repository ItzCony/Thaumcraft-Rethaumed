package thaumcraft.common.entities.ai.combat;

import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import thaumcraft.common.entities.monster.cult.EntityCultist;

/** Port of 1.12.2 AICultistHurtByTarget: whoever hits one of the cult has all of it after him. */
public class AICultistHurtByTarget extends HurtByTargetGoal {
    public AICultistHurtByTarget(PathfinderMob mob) {
        super(mob);
        this.setAlertOthers();
    }

    @Override
    protected void alertOthers() {
        LivingEntity attacker = this.mob.getLastHurtByMob();
        double range = this.getFollowDistance();
        for (EntityCultist other : this.mob.level().getEntitiesOfClass(EntityCultist.class,
                this.mob.getBoundingBox().inflate(range, 10.0, range), EntitySelector.NO_SPECTATORS)) {
            if (attacker != null && other != this.mob && other.getTarget() == null && !other.isAlliedTo(attacker)) {
                this.alertOther(other, attacker);
            }
        }
    }
}
