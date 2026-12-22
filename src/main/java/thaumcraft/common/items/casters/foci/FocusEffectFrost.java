package thaumcraft.common.items.casters.foci;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 FocusEffectFrost: chills, slows and freezes water. */
public class FocusEffectFrost extends FocusEffectBase {
    public FocusEffectFrost() {
        super("FROST", "FOCUSELEMENTAL", Aspect.COLD);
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
        int power = this.getSettingValue("power");
        if (target instanceof EntityHitResult hit) {
            this.hurt(hit.getEntity(), THROWN, this.getDamageForDisplay(finalPower));
            if (hit.getEntity() instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * this.getSettingValue("duration"),
                        (int) (1.0F + power * finalPower / 3.0F)));
            }
        } else if (target instanceof BlockHitResult hit) {
            float radius = Math.min(16.0F, 2 * power * finalPower);
            BlockPos at = hit.getBlockPos();
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at.getX() - radius, at.getY() - radius, at.getZ() - radius),
                    BlockPos.containing(at.getX() + radius, at.getY() + radius, at.getZ() + radius))) {
                BlockState ice = Blocks.FROSTED_ICE.defaultBlockState();
                BlockState state = this.level().getBlockState(pos);
                if (within(pos, target, radius) && state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0
                        && this.level().isUnobstructed(ice, pos, CollisionContext.empty())) {
                    this.level().setBlockAndUpdate(pos, ice);
                    this.level().scheduleTick(pos.immutable(), Blocks.FROSTED_ICE, Mth.nextInt(this.level().getRandom(), 60, 120));
                }
            }
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5), range("duration", "focus.common.duration", 2, 10)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.2F, 1.0F + gaussian(caster, 0.05F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = 40 + random.nextInt(40);
        part.alpha = new float[] {1.0F, 0.0F};
        part.partStart = 8;
        part.grav = 0.033F;
        part.slowDown = 0.8;
        part.wander = new float[] {0.0025F, 1.0E-4F, 0.0025F};
        part.scale = new float[] {(float) (0.7F + random.nextGaussian() * 0.3F)};
        part.rotstart = random.nextFloat() * 3.0F;
        part.rot = (float) random.nextGaussian() / 4.0F;
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
