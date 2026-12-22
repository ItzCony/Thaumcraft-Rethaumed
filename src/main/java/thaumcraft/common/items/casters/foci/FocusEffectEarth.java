package thaumcraft.common.items.casters.foci;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.events.BlockBreaker;

/** Port of 1.12.2 FocusEffectEarth: a blow that breaks soft blocks as well. */
public class FocusEffectEarth extends FocusEffectBase {
    public FocusEffectEarth() {
        super("EARTH", "FOCUSELEMENTAL", Aspect.EARTH);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("power") * 3;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return 2 * this.getSettingValue("power") * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        this.impact(target.getLocation());
        float damage = this.getDamageForDisplay(finalPower);
        if (target instanceof EntityHitResult hit) {
            this.hurt(hit.getEntity(), THROWN, damage);
            return true;
        }
        if (target instanceof BlockHitResult hit && this.getPackage().getCaster() instanceof ServerPlayer player) {
            BlockState state = this.level().getBlockState(hit.getBlockPos());
            if (state.getDestroySpeed(this.level(), hit.getBlockPos()) <= damage / 25.0F) {
                BlockBreaker.add(this.level(), hit.getBlockPos(), state, player, false, false, 0, 1.0F, 0.0F, num, 0.1F);
            }
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.25F, 1.0F + gaussian(caster, 0.05F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = 0.4F;
        part.layer = 1;
        part.age = 20 + random.nextInt(10);
        part.alpha = new float[] {1.0F, 0.0F};
        part.partStart = 75 + random.nextInt(4);
        part.slowDown = 0.9;
        part.rot = (float) random.nextGaussian();
        float size = (float) (1.0 + random.nextGaussian() * 0.2F);
        part.scale = new float[] {size, size / 2.0F};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
