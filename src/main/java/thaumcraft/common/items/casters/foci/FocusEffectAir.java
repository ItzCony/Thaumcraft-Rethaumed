package thaumcraft.common.items.casters.foci;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 FocusEffectAir: throws back. */
public class FocusEffectAir extends FocusEffectBase {
    public FocusEffectAir() {
        super("AIR", "FOCUSELEMENTAL", Aspect.AIR);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("power") * 2;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return (1 + this.getSettingValue("power")) * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        this.impact(target.getLocation());
        this.level().playSound(null, target.getLocation().x, target.getLocation().y, target.getLocation().z, SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 0.5F, 0.66F);
        if (!(target instanceof EntityHitResult hit)) {
            return false;
        }
        float damage = this.getDamageForDisplay(finalPower);
        this.hurt(hit.getEntity(), THROWN, damage);
        if (hit.getEntity() instanceof LivingEntity living) {
            float yaw = living.getYRot() * Mth.DEG_TO_RAD;
            living.knockback(damage * 0.25F, trajectory != null ? -trajectory.direction().x : -Mth.sin(yaw),
                    trajectory != null ? -trajectory.direction().z : Mth.cos(yaw));
        }
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, ModSounds.WIND.get(), 0.125F, 2.0F);
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = -0.1F;
        part.age = 20 + random.nextInt(10);
        part.alpha = new float[] {0.5F, 0.0F};
        part.grid = 32;
        part.partStart = 337;
        part.partNum = 5;
        part.slowDown = 0.75;
        part.rot = (float) random.nextGaussian() / 2.0F;
        float size = (float) (2.0 + random.nextGaussian() * 0.5);
        part.scale = new float[] {size, size * 2.0F};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
