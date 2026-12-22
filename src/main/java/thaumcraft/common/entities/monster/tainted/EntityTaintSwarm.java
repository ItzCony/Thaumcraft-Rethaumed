package thaumcraft.common.entities.monster.tainted;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityTaintSwarm: thirty insects, which are only particles, and fly about near a taint seed. */
public class EntityTaintSwarm extends Monster implements ITaintedMob {
    private @Nullable BlockPos currentFlightTarget;
    /** One that was called up dies without a target, and does not look for any. Nothing in 1.12 called one. */
    private boolean summoned;
    private int attackTime;
    /** The insects; on the client. */
    private final List<Object> swarm = new ArrayList<>();

    public EntityTaintSwarm(EntityType<? extends EntityTaintSwarm> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    @Override
    protected void registerGoals() {}

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof ITaintedMob) && super.canAttack(target);
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return other instanceof ITaintedMob || super.considersEntityAsAlly(other);
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.6, 1.0));
        if (this.level().isClientSide()) {
            this.swarm.removeIf(insect -> !FXDispatcher.INSTANCE.isAlive(insect));
            if (this.swarm.size() < 30) {
                this.swarm.add(FXDispatcher.INSTANCE.swarmParticleFX(this, 0.22F, 15.0F, 0.08F));
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.attackTime > 0) {
            this.attackTime--;
        }
        LivingEntity target = this.getTarget();
        if (target == null) {
            if (this.summoned) {
                this.hurtServer(level, this.damageSources().generic(), 5.0F);
            }
            BlockPos way = this.currentFlightTarget;
            if (way == null || !level.getBlockState(way).isAir() || way.getY() <= level.getMinY()
                    || way.getY() > level.getHeight(Heightmap.Types.MOTION_BLOCKING, way.getX(), way.getZ()) + 2
                    || !TaintHelper.isNearTaintSeed(level, way) || this.random.nextInt(30) == 0 || way.distToCenterSqr(this.position()) < 4.0) {
                way = BlockPos.containing(this.position()).offset(this.random.nextInt(7) - this.random.nextInt(7), this.random.nextInt(6) - 2,
                        this.random.nextInt(7) - this.random.nextInt(7));
                this.currentFlightTarget = way;
            }
            this.flyTo(new Vec3(way.getX() + 0.5, way.getY() + 0.1, way.getZ() + 0.5), 0.015);
            if (!this.summoned) {
                this.setTarget(level.getNearestPlayer(this, 8.0));
            }
        } else {
            this.flyTo(target.getEyePosition(), 0.025);
            if (!this.isAlive() || !target.isAlive()) {
                this.setTarget(null);
            } else if (this.getSensing().hasLineOfSight(target)) {
                this.sting(level, target);
            }
        }
        if (this.getTarget() instanceof Player player && player.getAbilities().invulnerable) {
            this.setTarget(null);
        }
    }

    private void flyTo(Vec3 to, double haste) {
        Vec3 way = to.subtract(this.position());
        Vec3 motion = this.getDeltaMovement();
        motion = motion.add((Math.signum(way.x) * 0.5 - motion.x) * haste, (Math.signum(way.y) * 0.7 - motion.y) * 0.1,
                (Math.signum(way.z) * 0.5 - motion.z) * haste);
        this.setDeltaMovement(motion);
        this.setYRot((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F);
    }

    /** Weakens, and does not knock back. */
    private void sting(ServerLevel level, LivingEntity target) {
        if (this.attackTime > 0 || this.distanceTo(target) >= 3.0F || target.getBoundingBox().maxY <= this.getBoundingBox().minY
                || target.getBoundingBox().minY >= this.getBoundingBox().maxY) {
            return;
        }
        if (this.summoned) {
            target.setLastHurtByPlayer(Util.NIL_UUID, 100);
        }
        this.attackTime = 15 + this.random.nextInt(10);
        Vec3 motion = target.getDeltaMovement();
        if (this.doHurtTarget(level, target)) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
        }
        target.setDeltaMovement(motion);
        this.playSound(ModSounds.SWARMATTACK.get(), 0.3F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("summoned", this.summoned);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.summoned = input.getBooleanOr("summoned", false);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getMaxLocalRawBrightness(this.blockPosition()) <= this.random.nextInt(7);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    @Override
    protected float getSoundVolume() {
        return 0.1F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SWARM.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SWARMATTACK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SWARMATTACK.get();
    }
}
