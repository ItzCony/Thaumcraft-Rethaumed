package thaumcraft.common.entities.monster.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.ai.combat.AILongRangeAttack;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.entities.projectile.EntityEldritchOrb;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.fx.BlockArcPayload;
import thaumcraft.common.lib.network.fx.SonicPayload;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityEldritchWarden: once its shield is gone it goes home and covers the floor with sap. */
public class EntityEldritchWarden extends EntityThaumcraftBoss implements RangedAttackMob, IEldritchMob {
    private static final EntityDataAccessor<Byte> NAME = SynchedEntityData.defineId(EntityEldritchWarden.class, EntityDataSerializers.BYTE);
    private static final String[] TITLES = {"Aphoom-Zhah", "Basatan", "Chaugnar Faugn", "Mnomquah", "Nyogtha", "Oorn", "Shaikorth", "Rhan-Tegoth",
            "Rhogog", "Shudde M'ell", "Vulthoom", "Yag-Kosha", "Yibb-Tstll", "Zathog", "Zushakon"};
    private static final byte LIFT_LEFT = 15;
    private static final byte LIFT_RIGHT = 16;
    private static final byte LIFT_BOTH = 17;
    private static final byte RISE = 18;
    /** How long it takes to come out of the ground. */
    public static final int RISE_TIME = 150;
    private static final float SHIELD = 264.0F;
    private final ServerBossEvent shieldEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), Component.empty(),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    /** How high the arms go when it throws, on the client. */
    public float armLiftL;
    public float armLiftR;
    private boolean lastBlast;
    /** It happens once. */
    private boolean fieldFrenzy;
    private int fieldFrenzyCounter;

    public EntityEldritchWarden(EntityType<? extends EntityEldritchWarden> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBossAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.MAX_ABSORPTION, SHIELD);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new AILongRangeAttack<>(this, 3.0, 1.0, 20, 40, 24.0F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, false));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, EntityCultist.class, true));
    }

    @Override
    public Component getChampionName(Component modifier) {
        return Component.translatable("entity.thaumcraft.eldritch_warden.custom", TITLES[this.entityData.get(NAME)], modifier);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(NAME, (byte) 0);
    }

    /** On the client as well: how much of {@link #RISE_TIME} is left. */
    public int getSpawnTimer() {
        return this.spawnTimer;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        this.spawnTimer = RISE_TIME;
        this.entityData.set(NAME, (byte) this.random.nextInt(TITLES.length));
        this.setAbsorptionAmount(this.getAbsorptionAmount() + SHIELD);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.fieldFrenzyCounter == 0) {
            super.customServerAiStep(level);
        }
        if (this.invulnerableTime <= 0 && this.tickCount % 25 == 0 && this.getAbsorptionAmount() < SHIELD) {
            this.setAbsorptionAmount(this.getAbsorptionAmount() + 1.0F);
        }
        this.shieldEvent.setProgress(Math.min(1.0F, this.getAbsorptionAmount() / SHIELD));
    }

    @Override
    public void tick() {
        if (this.spawnTimer == RISE_TIME && !this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, RISE);
        }
        super.tick();
        if (!this.level().isClientSide()) {
            return;
        }
        this.armLiftL = Math.max(0.0F, this.armLiftL - 0.05F);
        this.armLiftR = Math.max(0.0F, this.armLiftR - 0.05F);
        FXDispatcher.INSTANCE.wispFXEG(this.getX() + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F, this.getY(0.25),
                this.getZ() + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F, this);
        if (this.spawnTimer > 0) {
            float out = Math.max(1.0F, this.getBbHeight() * (RISE_TIME - this.spawnTimer) / RISE_TIME);
            for (int i = 0; i < 33; i++) {
                FXDispatcher.INSTANCE.smokeSpiral(this.getX(), this.getY() + out / 2.0F, this.getZ(), out, this.random.nextInt(360), Mth.floor(this.getY()) - 1, 0x22112F);
            }
        }
    }

    /** It leaves sap where it goes. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            BlockPos pos = BlockPos.containing(this.getX() + (i % 2 * 2 - 1) * 0.25F, this.getY(), this.getZ() + (i / 2 * 2 - 1) * 0.25F);
            if (level.isEmptyBlock(pos)) {
                level.setBlockAndUpdate(pos, ModBlocks.EFFECT_SAP.get().defaultBlockState());
            }
        }
        if (this.fieldFrenzyCounter > 0) {
            if (this.fieldFrenzyCounter == 150) {
                this.teleportHome(level);
            }
            this.performFieldFrenzy(level);
        }
    }

    /** Ring after ring around it. */
    private void performFieldFrenzy(ServerLevel level) {
        if (this.fieldFrenzyCounter < 121 && this.fieldFrenzyCounter % 10 == 0) {
            level.broadcastEntityEvent(this, LIFT_BOTH);
            double radius = (150 - this.fieldFrenzyCounter) / 8.0;
            int step = 1 + this.fieldFrenzyCounter / 8;
            for (int i = 0; i < 180 / step; i++) {
                double angle = Math.toRadians(i * 2 * step);
                BlockPos pos = this.blockPosition().offset((int) (radius * Math.cos(angle)), 0, (int) (radius * Math.sin(angle)));
                if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).isRedstoneConductor(level, pos.below())) {
                    level.setBlockAndUpdate(pos, ModBlocks.EFFECT_SAP.get().defaultBlockState());
                    level.scheduleTick(pos, ModBlocks.EFFECT_SAP.get(), 250 + this.random.nextInt(150));
                    if (this.random.nextFloat() < 0.3F) {
                        PacketDistributor.sendToPlayersNear(level, null, this.getX(), this.getY(), this.getZ(), 32.0,
                                new BlockArcPayload(pos, this, 0.5F + this.random.nextFloat() * 0.2F, 0.0F, 0.5F + this.random.nextFloat() * 0.2F));
                    }
                }
            }
            this.playSound(ModSounds.ZAP.get(), 1.0F, 0.9F + this.random.nextFloat() * 0.1F);
        }
        this.fieldFrenzyCounter--;
    }

    /** Home, or one of twenty places around when it is blocked: 1.12 picked those, but only ever looked at home. */
    private void teleportHome(ServerLevel level) {
        BlockPos home = this.getHomePosition();
        EntityTeleportEvent.EnderEntity event = EventHooks.onEnderTeleport(this, home.getX(), home.getY(), home.getZ());
        if (event.isCanceled()) {
            return;
        }
        Vec3 from = this.position();
        BlockPos to = BlockPos.containing(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        for (int tries = 0; tries <= 20; tries++) {
            BlockPos place = tries == 0 ? to : to.offset(this.random.nextInt(8) - this.random.nextInt(8), 0, this.random.nextInt(8) - this.random.nextInt(8));
            if (!level.isLoaded(place) || !level.getBlockState(place.below()).blocksMotion() || level.getBlockState(place).blocksMotion()) {
                continue;
            }
            this.setPos(place.getX() + 0.5, place.getY() + 0.1, place.getZ() + 0.5);
            if (level.noCollision(this)) {
                this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
                return;
            }
        }
        this.setPos(from);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return this.fieldFrenzyCounter > 0 || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableTo(level, source) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.WITHER)) {
            return false;
        }
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && !this.fieldFrenzy && this.getAbsorptionAmount() <= 0.0F) {
            this.fieldFrenzy = true;
            this.fieldFrenzyCounter = 150;
        }
        return hurt;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (this.random.nextFloat() > 0.2F) {
            this.lastBlast = !this.lastBlast;
            this.level().broadcastEntityEvent(this, this.lastBlast ? LIFT_RIGHT : LIFT_LEFT);
            EntityEldritchOrb blast = new EntityEldritchOrb(this.level(), this, this.lastBlast, 0.13);
            blast.shoot(target.getX() + target.getDeltaMovement().x - this.getX(), target.getY() - this.getY() - target.getBbHeight() / 2.0F,
                    target.getZ() + target.getDeltaMovement().z - this.getZ(), 1.0F, 2.0F);
            this.playSound(ModSounds.EGATTACK.get(), 2.0F, 1.0F + this.random.nextFloat() * 0.1F);
            this.level().addFreshEntity(blast);
        } else if (this.hasLineOfSight(target)) {
            PacketDistributor.sendToPlayersNear((ServerLevel) this.level(), null, this.getX(), this.getY(), this.getZ(), 32.0, new SonicPayload(this.getId()));
            float yaw = this.getYRot() * Mth.DEG_TO_RAD;
            target.push(-Mth.sin(yaw) * 1.5F, 0.1, Mth.cos(yaw) * 1.5F);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0));
            if (target instanceof ServerPlayer player) {
                WarpEvents.addWarp(player, WarpType.TEMPORARY, 3 + this.random.nextInt(3));
            }
            this.playSound(ModSounds.EGSCREECH.get(), 4.0F, 1.0F + this.random.nextFloat() * 0.1F);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case LIFT_LEFT -> this.armLiftL = 0.5F;
            case LIFT_RIGHT -> this.armLiftR = 0.5F;
            case LIFT_BOTH -> this.armLiftL = this.armLiftR = 0.9F;
            case RISE -> this.spawnTimer = RISE_TIME;
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof IEldritchMob) && super.canAttack(target);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.shieldEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.shieldEvent.removePlayer(player);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putByte("title", this.entityData.get(NAME));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(NAME, input.getByteOr("title", (byte) 0));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.EGIDLE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.EGDEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }
}
