package thaumcraft.common.items.casters.foci;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 FocusEffectFire: burns what it hits. */
public class FocusEffectFire extends FocusEffectBase {
    public FocusEffectFire() {
        super("FIRE", "BASEAUROMANCY", Aspect.FIRE);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("duration") + this.getSettingValue("power") * 2;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return (3 + this.getSettingValue("power")) * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        this.impact(target.getLocation());
        int duration = this.getSettingValue("duration");
        if (target instanceof EntityHitResult hit) {
            if (hit.getEntity().fireImmune()) {
                return false;
            }
            this.hurt(hit.getEntity(), FIRE, this.getDamageForDisplay(finalPower));
            float fire = (1 + duration * duration) * finalPower;
            if (fire > 0.0F) {
                hit.getEntity().igniteForSeconds(Math.round(fire));
            }
            return true;
        }
        if (target instanceof BlockHitResult hit && duration > 0) {
            BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
            RandomSource random = this.level().getRandom();
            if (this.level().isEmptyBlock(pos) && random.nextFloat() < finalPower) {
                this.level().playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, random.nextFloat() * 0.4F + 0.8F);
                this.level().setBlock(pos, BaseFireBlock.getState(this.level(), pos), Block.UPDATE_ALL_IMMEDIATE);
                return true;
            }
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5), range("duration", "focus.fire.burn", 0, 5)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F + gaussian(caster, 0.05F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.grav = -0.2F;
        part.age = 10;
        part.alpha = new float[] {0.7F};
        part.partStart = 640;
        part.partNum = 10;
        part.slowDown = 0.75;
        part.scale = new float[] {(float) (1.5 + random.nextGaussian() * 0.2F)};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
