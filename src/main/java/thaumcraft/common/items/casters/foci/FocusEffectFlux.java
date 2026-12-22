package thaumcraft.common.items.casters.foci;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 FocusEffectFlux: magic that armor does not stop. */
public class FocusEffectFlux extends FocusEffectBase {
    public FocusEffectFlux() {
        super("FLUX", "FOCUSFLUX", Aspect.FLUX);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("power") * 3;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return (3 + this.getSettingValue("power")) * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        this.impact(target.getLocation());
        if (target instanceof EntityHitResult hit) {
            this.hurt(hit.getEntity(), MAGIC, this.getDamageForDisplay(finalPower));
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.CHORUS_FLOWER_GROW, 2.0F, 2.0F + gaussian(caster, 0.1F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = (int) (15.0F + 10.0F * random.nextFloat());
        part.redStart = 0.25F + random.nextFloat() * 0.25F;
        part.greenStart = 0.0F;
        part.blueStart = 0.25F + random.nextFloat() * 0.25F;
        part.alpha = new float[] {0.0F, 1.0F, 1.0F, 0.0F};
        part.partStart = 128;
        part.partNum = 14;
        part.scale = new float[] {2.0F + random.nextFloat(), 0.25F + random.nextFloat() * 0.25F};
        part.loop = true;
        part.slowDown = 0.9;
        part.grav = (float) (random.nextGaussian() * 0.1F);
        part.wander = new float[] {0.0125F, 0.0125F, 0.0125F};
        part.rot = (float) random.nextGaussian();
        part.delay = random.nextInt(4);
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX + random.nextGaussian() * 0.01, motionY + random.nextGaussian() * 0.01,
                motionZ + random.nextGaussian() * 0.01, part);
    }
}
