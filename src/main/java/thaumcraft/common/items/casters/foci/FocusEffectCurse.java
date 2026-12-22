package thaumcraft.common.items.casters.foci;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 FocusEffectCurse: poisons and weakens, or covers the ground with sap. */
public class FocusEffectCurse extends FocusEffectBase {
    private record Affliction(Holder<MobEffect> effect, int times) {}

    private static final List<Affliction> AFFLICTIONS = List.of(new Affliction(MobEffects.SLOWNESS, 1), new Affliction(MobEffects.WEAKNESS, 1),
            new Affliction(MobEffects.MINING_FATIGUE, 2), new Affliction(MobEffects.HUNGER, 3), new Affliction(MobEffects.UNLUCK, 3));

    public FocusEffectCurse() {
        super("CURSE", "FOCUSCURSE", Aspect.DEATH);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("duration") + this.getSettingValue("power") * 3;
    }

    @Override
    public float getDamageForDisplay(float finalPower) {
        return (1.0F + this.getSettingValue("power")) * finalPower;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        Vec3 at = target.getLocation();
        PacketDistributor.sendToPlayersNear(this.level(), null, at.x, at.y, at.z, 64.0,
                new BlockBamfPayload(at, Optional.of(6946821), true, true, Optional.empty()));
        if (target instanceof EntityHitResult hit) {
            this.hurt(hit.getEntity(), MAGIC, this.getDamageForDisplay(finalPower));
            if (hit.getEntity() instanceof LivingEntity living) {
                int duration = 20 * this.getSettingValue("duration");
                int strength = Math.max(0, (int) (this.getSettingValue("power") * finalPower / 2.0F));
                living.addEffect(new MobEffectInstance(MobEffects.POISON, duration, strength));
                // each one that takes makes the next less likely
                float chance = 0.85F;
                for (Affliction next : AFFLICTIONS) {
                    if (this.level().getRandom().nextFloat() < chance) {
                        living.addEffect(new MobEffectInstance(next.effect(), duration * next.times(), strength));
                        chance -= 0.15F;
                    }
                }
            }
        } else if (target instanceof BlockHitResult hit) {
            float radius = (float) Math.min(8.0, 1.5 * this.getSettingValue("power") * finalPower);
            BlockPos center = hit.getBlockPos();
            for (BlockPos pos : BlockPos.betweenClosed(
                    BlockPos.containing(center.getX() - radius, center.getY() - radius, center.getZ() - radius),
                    BlockPos.containing(center.getX() + radius, center.getY() + radius, center.getZ() + radius))) {
                if (within(pos, target, radius) && this.level().isEmptyBlock(pos.above())
                        && this.level().getBlockState(pos).isCollisionShapeFullBlock(this.level(), pos)) {
                    this.level().setBlockAndUpdate(pos.above(), ModBlocks.EFFECT_SAP.get().defaultBlockState());
                }
            }
        }
        return false;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.common.power", 1, 5), range("duration", "focus.common.duration", 1, 10)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.ELDER_GUARDIAN_CURSE, 0.15F, 1.0F + caster.level().getRandom().nextFloat() / 2.0F);
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = 8;
        part.redStart = 0.41F + random.nextFloat() * 0.2F;
        part.greenStart = 0.0F;
        part.blueStart = 0.019F + random.nextFloat() * 0.2F;
        part.alpha = new float[] {0.0F, random.nextFloat(), random.nextFloat(), random.nextFloat(), 0.0F};
        part.grid = 16;
        part.partStart = 72 + random.nextInt(4);
        part.scale = new float[] {2.0F + random.nextFloat() * 4.0F};
        part.slowDown = 0.9;
        part.rotstart = random.nextFloat();
        part.delay = random.nextInt(4);
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
