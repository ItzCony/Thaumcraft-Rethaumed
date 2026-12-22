package thaumcraft.common.entities.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 EntityFireBat: a burning bat of the nether, which now and then blows itself up. */
public class EntityFireBat extends Monster {
    private static final EntityDataAccessor<Boolean> HANGING = SynchedEntityData.defineId(EntityFireBat.class, EntityDataSerializers.BOOLEAN);
    private @Nullable BlockPos currentFlightTarget;
    private int attackTime;

    public EntityFireBat(EntityType<? extends EntityFireBat> type, Level level) {
        super(type, level);
        this.setHanging(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(HANGING, false);
    }

    public boolean isHanging() {
        return this.entityData.get(HANGING);
    }

    public void setHanging(boolean hanging) {
        this.entityData.set(HANGING, hanging);
    }

    @Override
    public void aiStep() {
        if (this.level() instanceof ServerLevel level && this.isInWaterOrRain()) {
            this.hurtServer(level, this.damageSources().drown(), 1.0F);
        }
        super.aiStep();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isHanging()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setPos(this.getX(), Mth.floor(this.getY()) + 1.0 - this.getBbHeight(), this.getZ());
        } else {
            this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.6, 1.0));
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.attackTime > 0) {
            this.attackTime--;
        }
        BlockPos pos = this.blockPosition();
        boolean roof = level.getBlockState(pos.above()).isRedstoneConductor(level, pos.above());
        if (this.isHanging()) {
            if (roof && this.random.nextInt(200) == 0) {
                this.yHeadRot = this.random.nextInt(360);
            }
            if (!roof || level.getNearestPlayer(this, 4.0) != null) {
                this.setHanging(false);
                level.levelEvent(null, LevelEvent.SOUND_BAT_LIFTOFF, pos, 0);
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null) {
            BlockPos way = this.currentFlightTarget;
            if (way == null || !level.getBlockState(way).isAir() || way.getY() <= level.getMinY()
                    || this.random.nextInt(30) == 0 || way.distToCenterSqr(this.position()) < 4.0) {
                way = Flight.somewhere(this);
                this.currentFlightTarget = way;
            }
            Flight.towards(this, way, 0.1);
            if (this.random.nextInt(100) == 0 && roof) {
                this.setHanging(true);
            }
            this.setTarget(level.getNearestPlayer(this, 12.0));
        } else {
            Flight.towards(this, target.position().add(0.0, target.getEyeHeight() * 0.66, 0.0), 0.1);
            if (!target.isAlive()) {
                this.setTarget(null);
            } else if (this.isAlive() && this.getSensing().hasLineOfSight(target)) {
                this.bite(level, target);
            }
        }
        if (this.getTarget() instanceof Player player && player.getAbilities().invulnerable) {
            this.setTarget(null);
        }
    }

    private void bite(ServerLevel level, LivingEntity target) {
        if (this.attackTime > 0 || this.distanceTo(target) >= Math.max(2.5F, target.getBbWidth() * 1.1F)
                || target.getBoundingBox().maxY <= this.getBoundingBox().minY || target.getBoundingBox().minY >= this.getBoundingBox().maxY) {
            return;
        }
        this.attackTime = 20 + this.random.nextInt(20);
        if (this.random.nextInt(10) == 0) {
            target.invulnerableTime = 0;
            level.explode(this, this.getX(), this.getY(), this.getZ(), 1.5F, false, Level.ExplosionInteraction.NONE);
            this.discard();
        }
        this.playSound(SoundEvents.BAT_HURT, 0.5F, 0.9F + this.random.nextFloat() * 0.2F);
        this.doHurtTarget(level, target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableTo(level, source) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        this.setHanging(false);
        return super.hurtServer(level, source, damage);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getRawBrightness(this.blockPosition(), 0) <= this.random.nextInt(7);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("hang", this.isHanging());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setHanging(input.getBooleanOr("hang", false));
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
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    @Override
    protected float getSoundVolume() {
        return 0.1F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.95F;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isHanging() && this.random.nextInt(4) != 0 ? null : SoundEvents.BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }
}
