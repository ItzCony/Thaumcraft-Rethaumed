package thaumcraft.common.entities.ai.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** Port of 1.12.2 EntityCritterAIAttackMelee: also for those that were never meant to attack, the bigger the harder. */
public class EntityCritterAIAttackMelee extends MeleeAttackGoal {
    public EntityCritterAIAttackMelee(PathfinderMob mob, double speed, boolean followUnseen) {
        super(mob, speed, followUnseen);
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target) {
        if (this.mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
            super.checkAndPerformAttack(target);
        } else if (this.canPerformAttack(target)) {
            this.resetAttackCooldown();
            this.mob.swing(InteractionHand.MAIN_HAND);
            DamageSource source = this.mob.damageSources().mobAttack(this.mob);
            float damage = Math.max(2.0F, (this.mob.getBbHeight() + this.mob.getBbWidth()) * 2.0F);
            if (target.hurtServer((ServerLevel) this.mob.level(), source, damage)) {
                this.mob.setLastHurtMob(target);
            }
        }
    }
}
