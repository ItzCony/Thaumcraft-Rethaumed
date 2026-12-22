package thaumcraft.common.entities.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntitySpellBat: a bat of magic that seeks out enemies, or friends, and bites them with the rest of a focus. */
public class EntitySpellBat extends Monster implements IEntityWithComplexSpawn {
    private static final EntityDataAccessor<Boolean> FRIENDLY = SynchedEntityData.defineId(EntitySpellBat.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFE = 600;

    private FocusPackage focusPackage = new FocusPackage();
    private @Nullable BlockPos currentFlightTarget;
    private int attackTime;
    private FocusEffect @Nullable [] effects;
    /** Client: of its effects. */
    public int color = 0xFFFFFF;

    public EntitySpellBat(EntityType<? extends EntitySpellBat> type, Level level) {
        super(type, level);
    }

    /** @param friendly whether it seeks friends instead of enemies */
    public EntitySpellBat(FocusPackage pack, boolean friendly) {
        super(ModEntities.SPELL_BAT.get(), pack.world);
        this.focusPackage = pack;
        this.entityData.set(FRIENDLY, friendly);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FRIENDLY, false);
    }

    public boolean isFriendly() {
        return this.entityData.get(FRIENDLY);
    }

    // ------------------------------------------------------------------ whose it is

    @Override
    public @Nullable PlayerTeam getTeam() {
        LivingEntity owner = this.focusPackage.getCaster();
        return owner != null ? owner.getTeam() : super.getTeam();
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        LivingEntity owner = this.focusPackage.getCaster();
        return other == owner || (owner == null ? super.considersEntityAsAlly(other) : owner.isAlliedTo(other));
    }

    // ------------------------------------------------------------------ life

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && (this.tickCount > LIFE || this.focusPackage.getCaster() == null)) {
            this.discard();
        }
        this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.6, 1.0));
        if (this.isAlive() && this.level().isClientSide()) {
            this.animate();
        }
    }

    private void animate() {
        if (this.effects == null) {
            this.effects = this.focusPackage.getFocusEffects();
            if (this.effects.length > 0) {
                this.color = ItemFocus.mixColors(this.effects);
            }
        }
        if (this.effects.length > 0) {
            this.effects[this.random.nextInt(this.effects.length)].renderParticleFX(this.level(), this.getX() + this.random.nextGaussian() * 0.125,
                    this.getY() + this.getBbHeight() / 2.0F + this.random.nextGaussian() * 0.125, this.getZ() + this.random.nextGaussian() * 0.125,
                    0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.attackTime > 0) {
            this.attackTime--;
        }
        LivingEntity target = this.getTarget();
        this.zza = 0.5F;
        if (target == null) {
            BlockPos way = this.currentFlightTarget;
            if (way == null || !level.getBlockState(way).isAir() || way.getY() <= level.getMinY()
                    || this.random.nextInt(30) == 0 || way.distToCenterSqr(this.position()) < 4.0) {
                way = Flight.somewhere(this);
                this.currentFlightTarget = way;
            }
            Flight.towards(this, way, 0.1);
            this.setTarget(this.findTarget(level));
        } else {
            Flight.towards(this, target.position().add(0.0, target.getEyeHeight() * 0.66, 0.0), 0.1);
            if (!target.isAlive()) {
                this.setTarget(null);
            } else if (this.isAlive() && this.getSensing().hasLineOfSight(target)) {
                this.bite(target);
            }
        }
        if (!this.isFriendly() && this.getTarget() instanceof Player player && player.getAbilities().invulnerable) {
            this.setTarget(null);
        }
    }

    /** It loses some of its own life with each bite. */
    private void bite(LivingEntity target) {
        LivingEntity owner = this.focusPackage.getCaster();
        if (owner == null || this.attackTime > 0 || this.distanceTo(target) >= Math.max(2.5F, target.getBbWidth() * 1.1F)
                || target.getBoundingBox().maxY <= this.getBoundingBox().minY || target.getBoundingBox().minY >= this.getBoundingBox().maxY) {
            return;
        }
        this.attackTime = 40;
        Vec3 middle = target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0);
        FocusEngine.runFocusPackage(this.focusPackage.copy(owner), new Trajectory[] {new Trajectory(this.position(), middle.subtract(this.position()))},
                new HitResult[] {new EntityHitResult(target, middle)});
        this.setHealth(this.getHealth() - 1.0F);
        this.playSound(SoundEvents.BAT_HURT, 0.5F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    private @Nullable LivingEntity findTarget(ServerLevel level) {
        LivingEntity owner = this.focusPackage.getCaster();
        LivingEntity nearest = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(12.0), e -> e != this)) {
            boolean wanted = owner != null && e.isAlive() && EntityUtils.isFriendly(owner, e) == this.isFriendly()
                    && (this.isFriendly() || !this.isAlliedTo(e));
            if (wanted && (nearest == null || this.distanceToSqr(e) < this.distanceToSqr(nearest))) {
                nearest = e;
            }
        }
        return nearest;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    // ------------------------------------------------------------------ how it behaves

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isFriendly()) {
            super.doPush(entity);
        }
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
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    // ------------------------------------------------------------------ data

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buf) {
        buf.writeNbt(this.focusPackage.serialize());
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buf) {
        this.readPackage(buf.readNbt());
    }

    private void readPackage(CompoundTag nbt) {
        this.focusPackage = new FocusPackage();
        this.focusPackage.world = this.level();
        this.focusPackage.deserialize(nbt);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("pack", CompoundTag.CODEC, this.focusPackage.serialize());
        output.putBoolean("friendly", this.isFriendly());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(FRIENDLY, input.getBooleanOr("friendly", false));
        input.read("pack", CompoundTag.CODEC).ifPresent(this::readPackage);
    }
}
