package thaumcraft.common.entities.monster.cult;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import thaumcraft.common.entities.ai.combat.AIAltarFocus;
import thaumcraft.common.entities.ai.combat.AICultistHurtByTarget;
import thaumcraft.common.entities.ai.combat.AILongRangeAttack;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.projectile.EntityGolemOrb;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityCultistCleric: throws fire and lightning, or feeds the thing at its home with a ritual. */
public class EntityCultistCleric extends EntityCultist implements RangedAttackMob, IEntityWithComplexSpawn {
    private static final EntityDataAccessor<Boolean> RITUALIST = SynchedEntityData.defineId(EntityCultistCleric.class, EntityDataSerializers.BOOLEAN);
    private static final byte ANGRY = 19;

    public EntityCultistCleric(EntityType<? extends EntityCultistCleric> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCultistAttributes(24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AIAltarFocus(this));
        this.goalSelector.addGoal(2, new AILongRangeAttack<>(this, 2.0, 1.0, 20, 40, 24.0F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 0.8));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new AICultistHurtByTarget(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, EntityEldritchGuardian.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractIllager.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(RITUALIST, false);
    }

    public boolean isRitualist() {
        return this.entityData.get(RITUALIST);
    }

    public void setRitualist(boolean ritualist) {
        this.entityData.set(RITUALIST, ritualist);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.CRIMSON_ROBE_HELM.get()));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CRIMSON_ROBE_CHEST.get()));
        this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CRIMSON_ROBE_LEGS.get()));
        if (random.nextFloat() < (difficulty.getDifficulty() == Difficulty.HARD ? 0.3F : 0.1F)) {
            this.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CRIMSON_BOOTS.get()));
        }
    }

    @Override
    protected void populateDefaultEquipmentEnchantments(net.minecraft.world.level.ServerLevelAccessor level, RandomSource random, DifficultyInstance difficulty) {}

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        this.swing(InteractionHand.MAIN_HAND);
        if (this.random.nextFloat() > 0.66F) {
            EntityGolemOrb blast = new EntityGolemOrb(this.level(), this, target, true);
            Vec3 way = target.position().add(target.getDeltaMovement().scale(10.0)).subtract(this.position()).normalize();
            blast.setPos(blast.position().add(way));
            blast.shoot(way.x, way.y, way.z, 0.66F, 3.0F);
            this.playSound(ModSounds.EGATTACK.get(), 1.0F, 1.0F + this.random.nextFloat() * 0.1F);
            this.level().addFreshEntity(blast);
        } else {
            double x = target.getX() - this.getX();
            double y = target.getY(0.5) - this.getY(0.5);
            double z = target.getZ() - this.getZ();
            float spread = Mth.sqrt(power) * 0.5F;
            this.level().levelEvent(null, LevelEvent.SOUND_BLAZE_FIREBALL, this.blockPosition(), 0);
            for (int i = 0; i < 3; i++) {
                // the 0.4 is what 1.12 added to every fireball
                SmallFireball fireball = new SmallFireball(this.level(), this, new Vec3(
                        x + this.random.nextGaussian() * spread + this.random.nextGaussian() * 0.4, y + this.random.nextGaussian() * 0.4,
                        z + this.random.nextGaussian() * spread + this.random.nextGaussian() * 0.4));
                fireball.setPos(fireball.getX(), this.getY(0.5) + 0.5, fireball.getZ());
                this.level().addFreshEntity(fireball);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableTo(level, source)) {
            return false;
        }
        this.setRitualist(false);
        return super.hurtServer(level, source, damage);
    }

    /** During a ritual it stares at what it feeds. */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && this.isRitualist()) {
            Vec3 way = Vec3.atLowerCornerWithOffset(this.getHomePosition(), 0.5, 1.5, 0.5).subtract(this.getEyePosition());
            float pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
            float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0F;
            this.setXRot(Mth.approachDegrees(this.getXRot(), pitch, 10.0F));
            this.yHeadRot = Mth.approachDegrees(this.yHeadRot, yaw, this.getMaxHeadXRot());
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return !this.isRitualist();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHANT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ANGRY) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.ANGRY_VILLAGER, this.getRandomX(1.0), this.getY() + 0.5 + this.random.nextFloat() * this.getBbHeight(),
                        this.getRandomZ(1.0), this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("ritualist", this.isRitualist());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setRitualist(input.getBooleanOr("ritualist", false));
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(this.getHomePosition());
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buf) {
        BlockPos home = buf.readBlockPos();
        this.setHomeTo(home, 8);
    }
}
