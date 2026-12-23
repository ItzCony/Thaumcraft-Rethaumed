package thaumcraft.common.entities.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.init.ModSounds;
import thaumcraft.mixin.EntityAccessor;

/** Port of 1.12.2 EntityEldritchCrab: without its helm it jumps onto heads and stays there. */
public class EntityEldritchCrab extends Monster implements IEldritchMob {
    private static final EntityDataAccessor<Boolean> HELM = SynchedEntityData.defineId(EntityEldritchCrab.class, EntityDataSerializers.BOOLEAN);
    /** Who it sits on: nobody tells a player what is on their own head. */
    private static final EntityDataAccessor<Integer> RIDING = SynchedEntityData.defineId(EntityEldritchCrab.class, EntityDataSerializers.INT);
    private static final int NOBODY = -1;
    private int attackTime;

    public EntityEldritchCrab(EntityType<? extends EntityEldritchCrab> type, Level level) {
        super(type, level);
        this.xpReward = 6;
        this.getNavigation().setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.63F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, EntityCultist.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(HELM, false);
        entityData.define(RIDING, NOBODY);
    }

    public boolean hasHelm() {
        return this.entityData.get(HELM);
    }

    public void setHelm(boolean helm) {
        this.entityData.set(HELM, helm);
        // 1.12 wanted that as well, but set the speed before it could have a helm
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(helm ? 0.275 : 0.3);
    }

    @Override
    public int getArmorValue() {
        return this.hasHelm() ? 5 : 0;
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        boolean hard = level.getDifficulty() == Difficulty.HARD;
        this.setHelm(hard || this.random.nextFloat() < 0.33F);
        if (groupData == null) {
            Spider.SpiderEffectsGroupData effects = new Spider.SpiderEffectsGroupData();
            if (hard && this.random.nextFloat() < 0.1F * difficulty.getSpecialMultiplier()) {
                effects.setRandomEffect(this.random);
            }
            groupData = effects;
        }
        if (groupData instanceof Spider.SpiderEffectsGroupData effects && effects.effect != null) {
            this.addEffect(new MobEffectInstance(effects.effect, MobEffectInstance.INFINITE_DURATION));
        }
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    public void tick() {
        super.tick();
        this.attackTime--;
        if (this.tickCount < 20) {
            this.fallDistance = 0.0;
        }
        Entity mount = this.getVehicle();
        if (!(this.level() instanceof ServerLevel level)) {
            int riding = this.entityData.get(RIDING);
            if (mount == null && riding != NOBODY) {
                Entity found = this.level().getEntity(riding);
                if (found != null) {
                    this.startRiding(found);
                }
            } else if (mount != null && riding == NOBODY) {
                this.stopRiding();
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (mount == null && target != null && !target.isVehicle() && !this.onGround() && !this.hasHelm() && !target.isRemoved()
                && this.getY() - target.getY() >= target.getBbHeight() / 2.0F && this.distanceToSqr(target) < 4.0) {
            this.climb(target);
        }
        if (this.getVehicle() != null && !this.isRemoved() && this.attackTime <= 0) {
            this.attackTime = 10 + this.random.nextInt(10);
            this.doHurtTarget(level, this.getVehicle());
            if (this.random.nextFloat() < 0.2) {
                this.stopRiding();
            }
        }
        if (this.getVehicle() == null) {
            this.entityData.set(RIDING, NOBODY);
        }
    }

    /** Like startRiding, which does not let anything ride a player since 1.13. */
    private void climb(LivingEntity target) {
        if (target instanceof Player) {
            ((EntityAccessor) this).setVehicle(target);
            ((EntityAccessor) target).callAddPassenger(this);
        } else if (!this.startRiding(target)) {
            return;
        }
        this.entityData.set(RIDING, target.getId());
    }

    /** 1.12 put a rider at three quarters of the mount, and this one half a block higher. */
    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        return vehicle.getPassengerRidingPosition(this).subtract(vehicle.position()).subtract(0.0, vehicle.getBbHeight() * 0.75 + 0.5, 0.0);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (super.doHurtTarget(level, target)) {
            this.playSound(ModSounds.CRABCLAW.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
            return true;
        }
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (this.hasHelm() && this.getHealth() / this.getMaxHealth() <= 0.5F) {
            this.setHelm(false);
            this.playSound(SoundEvents.ITEM_BREAK.value(), 0.8F, 0.8F + this.random.nextFloat() * 0.4F);
        }
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return other instanceof EntityEldritchCrab;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("helm", this.hasHelm());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setHelm(input.getBooleanOr("helm", false));
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CRABTALK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GENERIC_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CRABDEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.15F, 1.0F);
    }
}
