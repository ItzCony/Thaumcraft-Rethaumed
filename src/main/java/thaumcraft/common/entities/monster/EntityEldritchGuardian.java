package thaumcraft.common.entities.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.ai.combat.AILongRangeAttack;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.entities.projectile.EntityEldritchOrb;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.MiscEventPayload;
import thaumcraft.common.lib.network.fx.SonicPayload;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityEldritchGuardian: it comes with the mist and can hardly be seen from afar. */
public class EntityEldritchGuardian extends Monster implements RangedAttackMob, IEldritchMob {
    private static final byte LIFT_LEFT = 15;
    private static final byte LIFT_RIGHT = 16;
    /** What it can absorb in the outer lands: half its health. */
    private static final int OUTER_SHIELD = 25;
    /** How high the arms go when it throws, on the client. */
    public float armLiftL;
    public float armLiftR;
    private boolean lastBlast;

    public EntityEldritchGuardian(EntityType<? extends EntityEldritchGuardian> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        this.getNavigation().setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.FOLLOW_RANGE, 40.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.ARMOR, 4.0).add(Attributes.MAX_ABSORPTION, OUTER_SHIELD);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new AILongRangeAttack<>(this, 8.0, 1.0, 20, 40, 24.0F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, EntityCultist.class, true));
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, source.is(Tags.DamageTypes.IS_MAGIC) ? damage / 2.0F : damage);
    }

    /** A burning one sets fire to what it strikes. 1.12 asked for a hand that is null, which it never is. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        int difficulty = level.getDifficulty().getId();
        if (hurt && this.getMainHandItem().isEmpty() && this.isOnFire() && this.random.nextFloat() < difficulty * 0.3F) {
            target.igniteForSeconds(2 * difficulty);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount % 100 == 0 && !BiomeHandler.isOuterLands(level) && level.getDifficulty() != Difficulty.EASY) {
                double range = level.getDifficulty() == Difficulty.HARD ? 576.0 : 256.0;
                for (ServerPlayer player : level.players()) {
                    if (player.isAlive() && player.distanceToSqr(this) < range) {
                        PacketDistributor.sendToPlayer(player, new MiscEventPayload(MiscEventPayload.SHORT_MIST));
                    }
                }
            }
            return;
        }
        this.armLiftL = Math.max(0.0F, this.armLiftL - 0.05F);
        this.armLiftR = Math.max(0.0F, this.armLiftR - 0.05F);
        FXDispatcher.INSTANCE.wispFXEG(this.getX() + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F, this.getY() + 0.22 * this.getBbHeight(),
                this.getZ() + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F, this);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.invulnerableTime <= 0 && this.tickCount % 25 == 0 && BiomeHandler.isOuterLands(level) && this.getAbsorptionAmount() < OUTER_SHIELD) {
            this.setAbsorptionAmount(this.getAbsorptionAmount() + 1.0F);
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        if (BiomeHandler.isOuterLands(level)) {
            this.setAbsorptionAmount(this.getAbsorptionAmount() + OUTER_SHIELD);
        }
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** One of them is enough for a place. */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return super.checkSpawnRules(level, reason) && level.getEntitiesOfClass(EntityEldritchGuardian.class,
                AABB.unitCubeFromLowerCorner(this.position()).inflate(32.0, 16.0, 32.0)).isEmpty();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (this.random.nextFloat() > 0.15F) {
            this.lastBlast = !this.lastBlast;
            this.level().broadcastEntityEvent(this, this.lastBlast ? LIFT_RIGHT : LIFT_LEFT);
            EntityEldritchOrb blast = new EntityEldritchOrb(this.level(), this, this.lastBlast, 0.0);
            Vec3 way = target.position().add(target.getDeltaMovement().scale(10.0)).subtract(this.position()).normalize();
            blast.shoot(way.x, way.y, way.z, 1.1F, 2.0F);
            this.playSound(ModSounds.EGATTACK.get(), 2.0F, 1.0F + this.random.nextFloat() * 0.1F);
            this.level().addFreshEntity(blast);
        } else if (this.hasLineOfSight(target)) {
            PacketDistributor.sendToPlayersNear((ServerLevel) this.level(), null, this.getX(), this.getY(), this.getZ(), 32.0, new SonicPayload(this.getId()));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 0));
            if (target instanceof ServerPlayer player) {
                WarpEvents.addWarp(player, WarpType.TEMPORARY, 1 + this.random.nextInt(3));
            }
            this.playSound(ModSounds.EGSCREECH.get(), 3.0F, 1.0F + this.random.nextFloat() * 0.1F);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case LIFT_LEFT -> this.armLiftL = 0.5F;
            case LIFT_RIGHT -> this.armLiftR = 0.5F;
            default -> super.handleEntityEvent(id);
        }
    }

    /** Not mutual: a crab that is hit hits back. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof IEldritchMob) && super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return !this.hasHome();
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

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }
}
