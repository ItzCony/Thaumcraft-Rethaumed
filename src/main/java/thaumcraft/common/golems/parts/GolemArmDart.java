package thaumcraft.common.golems.parts;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.common.entities.projectile.EntityGolemDart;
import thaumcraft.common.golems.ai.AIArrowAttack;

/** Port of 1.12.2 GolemArmDart. */
public class GolemArmDart implements GolemArm.IArmFunction {
    @Override
    public void onMeleeAttack(IGolemAPI golem, Entity target) {
    }

    @Override
    public void onRangedAttack(IGolemAPI golem, LivingEntity target, float range) {
        PathfinderMob shooter = golem.getGolemEntity();
        RandomSource random = shooter.getRandom();
        EntityGolemDart dart = new EntityGolemDart(golem.getGolemWorld(), shooter);
        dart.setBaseDamage((float) shooter.getAttributeValue(Attributes.ATTACK_DAMAGE) / 3.0F + range + random.nextGaussian() * 0.25);
        dart.shoot(target.getX() - shooter.getX(), target.getEyeY() + range * range - dart.getY(), target.getZ() - shooter.getZ(), 1.6F, 3.0F);
        golem.getGolemWorld().addFreshEntity(dart);
        shooter.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (random.nextFloat() * 0.4F + 0.8F));
    }

    @Override
    public <T extends Mob & RangedAttackMob> Goal getRangedAttackAI(T golem) {
        return new AIArrowAttack(golem, 1.0, 20, 25, 16.0F);
    }

    @Override
    public void onUpdateTick(IGolemAPI golem) {
    }
}
