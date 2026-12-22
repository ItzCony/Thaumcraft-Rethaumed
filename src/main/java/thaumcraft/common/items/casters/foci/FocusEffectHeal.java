package thaumcraft.common.items.casters.foci;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 FocusEffectHeal: heals the living and hurts the undead. */
public class FocusEffectHeal extends FocusEffectBase {
    public FocusEffectHeal() {
        super("HEAL", "FOCUSHEAL", Aspect.LIFE);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("power") * 4;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return -this.getSettingValue("power") * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        this.impact(target.getLocation());
        if (target instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
            float healed = this.getSettingValue("power") * finalPower;
            if (living.isInvertedHealAndHarm()) {
                this.hurt(living, MAGIC, healed * 1.5F);
            } else {
                living.heal(healed);
            }
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.heal.power", 1, 5)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.CHORUS_FLOWER_GROW, 2.0F, 2.0F + gaussian(caster, 0.1F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = (int) (10.0F + 10.0F * random.nextFloat());
        part.alpha = new float[] {0.0F, 0.7F, 0.7F, 0.0F};
        part.scale = new float[] {random.nextFloat() * 2.0F, random.nextFloat()};
        part.slowDown = 0.8;
        part.grav = (float) (random.nextGaussian() * 0.1F);
        part.wander = new float[] {0.0125F, 0.0125F, 0.0125F};
        part.rot = (float) random.nextGaussian();
        part.delay = random.nextInt(4);
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX + random.nextGaussian() * 0.01, motionY + random.nextGaussian() * 0.01,
                motionZ + random.nextGaussian() * 0.01, part);
    }
}
