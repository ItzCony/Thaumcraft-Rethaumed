package thaumcraft.common.entities.monster.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.BlockLoot;
import thaumcraft.common.entities.ai.combat.AILongRangeAttack;
import thaumcraft.common.entities.projectile.EntityGolemOrb;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityEldritchGolem: when it should die it loses its head instead, and then it throws lightning. */
public class EntityEldritchGolem extends EntityThaumcraftBoss implements IEldritchMob, RangedAttackMob {
    private static final EntityDataAccessor<Boolean> HEADLESS = SynchedEntityData.defineId(EntityEldritchGolem.class, EntityDataSerializers.BOOLEAN);
    private static final byte ATTACK = 4;
    private static final byte WAKE = 18;
    private static final byte ARC = 19;
    /** Ticks until it has raised its head and fights. */
    private static final int WAKE_TIME = 100;
    private static final float HEADLESS_EYES = 3.33F;
    /** It charges up to 150 and then throws until nothing is left. */
    private int beamCharge;
    private boolean chargingBeam;
    /** The end of the arc on the client, and how long it stays. */
    private BlockPos arc = BlockPos.ZERO;
    private int arcing;
    private int attackTimer;

    public EntityEldritchGolem(EntityType<? extends EntityEldritchGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBossAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 10.0).add(Attributes.MAX_HEALTH, 400.0).add(Attributes.ARMOR, 6.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, false));
        this.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public Component getChampionName(Component modifier) {
        return Component.translatable("entity.thaumcraft.eldritch_golem.custom", modifier);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(HEADLESS, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (HEADLESS.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    public boolean isHeadless() {
        return this.entityData.get(HEADLESS);
    }

    public int getSpawnTimer() {
        return this.spawnTimer;
    }

    private void loseHead() {
        this.entityData.set(HEADLESS, true);
        this.goalSelector.addGoal(2, new AILongRangeAttack<>(this, 3.0, 1.0, 5, 5, 24.0F));
    }

    /** The beam comes from there once the head is off. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dimensions = super.getDefaultDimensions(pose);
        return this.isHeadless() ? dimensions.withEyeHeight(HEADLESS_EYES) : dimensions;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("headless", this.isHeadless());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getBooleanOr("headless", false)) {
            this.loseHead();
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        this.spawnTimer = WAKE_TIME;
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** What the client sees of the blow: from 10 down to 0. */
    public int getAttackTimer() {
        return this.attackTimer;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.attackTimer > 0) {
            this.attackTimer--;
        }
        BlockPos pos = BlockPos.containing(this.getX(), this.getY() + 0.5, this.getZ());
        BlockState state = this.level().getBlockState(pos);
        boolean stomps = this.getDeltaMovement().horizontalDistanceSqr() > 2.5000003E-7F && this.random.nextInt(5) == 0;
        if (!(this.level() instanceof ServerLevel level)) {
            if (stomps && !state.isAir()) {
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), this.getRandomX(0.5), this.getY() + 0.1, this.getRandomZ(0.5),
                        4.0 * (this.random.nextFloat() - 0.5), 0.5, 4.0 * (this.random.nextFloat() - 0.5));
            }
            return;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (stomps && state.getBlock() instanceof BlockLoot || hardness >= 0.0F && hardness <= 0.15F) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public void tick() {
        if (this.spawnTimer == WAKE_TIME && !this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, WAKE); // 1.12 waited for a timer of 150 that never was
        }
        if (this.spawnTimer > 0) {
            this.heal(2.0F);
        }
        super.tick();
        if (!this.isHeadless()) {
            return;
        }
        if (this.level().isClientSide()) {
            this.spark();
            return;
        }
        if (this.beamCharge <= 0) {
            this.chargingBeam = true;
        }
        if (this.chargingBeam) {
            this.beamCharge++;
            this.level().broadcastEntityEvent(this, ARC);
            if (this.beamCharge == 150) {
                this.chargingBeam = false;
            }
        }
    }

    /** What comes out of the neck. */
    private void spark() {
        this.setXRot(0.0F);
        Vec3 front = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        if (this.random.nextInt(20) == 0) {
            float a = (this.random.nextFloat() - this.random.nextFloat()) / 3.0F;
            float b = (this.random.nextFloat() - this.random.nextFloat()) / 3.0F;
            FXDispatcher.INSTANCE.spark(this.getX() + front.x + a, this.getEyeY() - 0.75, this.getZ() + front.z + b,
                    3.0F, 0.65F + this.random.nextFloat() * 0.1F, 1.0F, 1.0F, 0.8F);
        }
        FXDispatcher.INSTANCE.drawVentParticles(this.getX() + front.x * 0.4, this.getEyeY() - 1.25, this.getZ() + front.z * 0.4, 0.0, 0.001, 0.0, 0x555555, 4.0F);
        if (this.arcing > 0) {
            FXDispatcher.INSTANCE.arcLightning(this.getX(), this.getY(0.5), this.getZ(), this.arc.getX() + 0.5, this.arc.getY() + 1, this.arc.getZ() + 0.5,
                    0.65F + this.random.nextFloat() * 0.1F, 1.0F, 1.0F, 1.0F - this.arcing / 10.0F);
            this.arcing--;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (damage > this.getHealth() && !this.isHeadless()) {
            this.loseHead();
            this.spawnTimer = WAKE_TIME;
            float yaw = this.getYRot() % 360.0F * Mth.DEG_TO_RAD;
            level.explode(this, this.getX() + Mth.cos(yaw) * 0.75F, this.getEyeY(), this.getZ() + Mth.sin(yaw) * 0.75F, 2.0F, false, Level.ExplosionInteraction.NONE);
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (this.attackTimer > 0) {
            return false;
        }
        this.attackTimer = 10;
        level.broadcastEntityEvent(this, ATTACK);
        boolean hurt = target.hurtServer(level, this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.75F);
        if (hurt) {
            target.push(0.0, 0.2, 0.0);
            if (this.isHeadless()) {
                float yaw = this.getYRot() * Mth.DEG_TO_RAD;
                target.push(-Mth.sin(yaw) * 1.5F, 0.1, Mth.cos(yaw) * 1.5F);
            }
        }
        return hurt;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!this.hasLineOfSight(target) || this.chargingBeam || this.beamCharge <= 0) {
            return;
        }
        this.beamCharge -= 15 + this.random.nextInt(5);
        this.getLookControl().setLookAt(target.getX(), target.getY(0.5), target.getZ(), 30.0F, 30.0F);
        Vec3 look = this.getViewVector(1.0F);
        EntityGolemOrb blast = new EntityGolemOrb(this.level(), this, target, false);
        blast.setPos(blast.getX() + look.x, blast.getY(), blast.getZ() + look.z);
        blast.shoot(target.getX() + target.getDeltaMovement().x - this.getX(), target.getY() - this.getY() - target.getBbHeight() / 2.0F,
                target.getZ() + target.getDeltaMovement().z - this.getZ(), 0.66F, 5.0F);
        this.playSound(ModSounds.EGATTACK.get(), 1.0F, 1.0F + this.random.nextFloat() * 0.1F);
        this.level().addFreshEntity(blast);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case ATTACK -> {
                this.attackTimer = 10;
                this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
            }
            case ARC -> {
                if (this.arcing == 0) {
                    this.findArc();
                }
            }
            case WAKE -> this.spawnTimer = WAKE_TIME;
            default -> super.handleEntityEvent(id);
        }
    }

    private void findArc() {
        float radius = 2.0F + this.random.nextFloat() * 2.0F;
        double angle = Math.toRadians(this.random.nextInt(360));
        BlockPos pos = BlockPos.containing(this.getX() + radius * Math.cos(angle), this.getY(), this.getZ() + radius * Math.sin(angle));
        // 1.12 went down with a number that it did not look at, so only what stood higher than its feet drew an arc
        for (int down = 0; down < 5 && this.level().isEmptyBlock(pos); down++) {
            pos = pos.below();
        }
        if (this.level().isEmptyBlock(pos.above()) && !this.level().isEmptyBlock(pos)) {
            this.arc = pos;
            this.arcing = 8 + this.random.nextInt(5);
            this.playSound(ModSounds.JACOBS.get(), 0.8F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof IEldritchMob) && super.canAttack(target);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 1.0F);
    }
}
