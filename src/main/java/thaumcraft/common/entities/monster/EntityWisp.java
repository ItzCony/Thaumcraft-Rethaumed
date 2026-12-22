package thaumcraft.common.entities.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.network.fx.WispZapPayload;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityWisp: a floating light of one aspect, which zaps who is near. */
public class EntityWisp extends Mob implements Enemy {
    private static final EntityDataAccessor<String> TYPE = SynchedEntityData.defineId(EntityWisp.class, EntityDataSerializers.STRING);
    private static final double RANGE_SQUARED = 16.0 * 16.0;
    private @Nullable BlockPos currentFlightTarget;
    private int aggroCooldown;
    private int attackCounter;

    public EntityWisp(EntityType<? extends EntityWisp> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(TYPE, "");
    }

    /** Unknown until its first tick. */
    public @Nullable Aspect getAspect() {
        return Aspect.getAspect(this.entityData.get(TYPE));
    }

    public void setAspect(Aspect aspect) {
        this.entityData.set(TYPE, aspect.getTag());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            this.setTarget(attacker);
            this.aggroCooldown = 200;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide()) {
            FXDispatcher.INSTANCE.burst(this.getX(), this.getY() + 0.45, this.getZ(), 1.0F);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (this.tickCount <= 1) {
                FXDispatcher.INSTANCE.burst(this.getX(), this.getY(), this.getZ(), 10.0F);
            }
            Aspect aspect = this.getAspect();
            if (this.random.nextBoolean() && aspect != null) {
                FXDispatcher.INSTANCE.drawWispParticles(this.getX() + this.spread(), this.getY() + this.spread(), this.getZ() + this.spread(), aspect.getColor());
            }
        }
        this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.6, 1.0));
    }

    private double spread() {
        return (this.random.nextFloat() - this.random.nextFloat()) * 0.7;
    }

    /** 1.12 EntityFlying.travel */
    @Override
    public void travel(Vec3 input) {
        this.travelFlying(input, 0.02F, 0.02F, 0.02F);
        if (this.onGround() && !this.isInWater() && !this.isInLava()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.getAspect() == null) {
            var aspects = this.random.nextInt(10) != 0 ? Aspect.getPrimalAspects() : Aspect.getCompoundAspects();
            this.setAspect(aspects.get(this.random.nextInt(aspects.size())));
        }
        this.fly(level);
        LivingEntity target = this.getTarget();
        if (target != null && (target.isRemoved() || target instanceof Player player && player.getAbilities().invulnerable)) {
            this.setTarget(null);
        }
        this.aggroCooldown--;
        if (this.random.nextInt(1000) == 0 && (this.getTarget() == null || this.aggroCooldown-- <= 0)) {
            this.setTarget(level.getNearestPlayer(this, 16.0));
            if (this.getTarget() != null) {
                this.aggroCooldown = 50;
            }
        }
        target = this.getTarget();
        if (this.isAlive() && target != null && target.distanceToSqr(this) < RANGE_SQUARED) {
            this.setYRot((float) (-Mth.atan2(target.getX() - this.getX(), target.getZ() - this.getZ()) * Mth.RAD_TO_DEG));
            this.yBodyRot = this.getYRot();
            if (this.getSensing().hasLineOfSight(target)) {
                if (++this.attackCounter == 20) {
                    this.zap(level, target);
                    this.attackCounter = -20 + this.random.nextInt(20);
                }
            } else if (this.attackCounter > 0) {
                this.attackCounter--;
            }
        }
    }

    private void fly(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target != null && this.getSensing().hasLineOfSight(target)) {
            if (this.distanceToSqr(target) > RANGE_SQUARED / 2.0) {
                Flight.towards(this, target.position().add(0.0, target.getEyeHeight() * 0.66, 0.0), 0.1);
            }
            return;
        }
        BlockPos way = this.currentFlightTarget;
        if (way == null || !level.getBlockState(way).isAir() || way.getY() <= level.getMinY()
                || way.getY() > level.getHeight(Heightmap.Types.MOTION_BLOCKING, way.getX(), way.getZ()) + 8
                || this.random.nextInt(30) == 0 || way.distToCenterSqr(this.position()) < 4.0) {
            way = Flight.somewhere(this);
            this.currentFlightTarget = way;
        }
        Flight.towards(this, way, 0.1);
    }

    /** Those who move are harder to hit. */
    private void zap(ServerLevel level, LivingEntity target) {
        this.playSound(ModSounds.ZAP.get(), 1.0F, 1.1F);
        PacketDistributor.sendToPlayersNear(level, null, this.getX(), this.getY(), this.getZ(), 32.0, new WispZapPayload(this.getId(), target.getId()));
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Vec3 motion = target.getDeltaMovement();
        boolean still = Math.abs(motion.x) <= 0.1F && Math.abs(motion.y) <= 0.1F && Math.abs(motion.z) <= 0.1F;
        if (this.random.nextFloat() < (still ? 0.66F : 0.4F)) {
            target.hurtServer(level, this.damageSources().mobAttack(this), still ? damage + 1.0F : damage);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        Aspect aspect = this.getAspect();
        if (aspect != null) {
            this.spawnAtLocation(level, ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect));
        }
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        BlockPos pos = this.blockPosition();
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.getEntitiesOfClass(EntityWisp.class, this.getBoundingBox().inflate(16.0)).size() >= 8
                || level.getBrightness(LightLayer.SKY, pos) > this.random.nextInt(32)) {
            return false;
        }
        int light = this.level().isThundering() ? level.getMaxLocalRawBrightness(pos, 10) : level.getMaxLocalRawBrightness(pos);
        return light <= this.random.nextInt(8);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 2;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("Type", this.entityData.get(TYPE));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(TYPE, input.getStringOr("Type", ""));
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.WISPLIVE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.LAVA_EXTINGUISH;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WISPDEAD.get();
    }
}
