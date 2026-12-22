package thaumcraft.common.entities.monster;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.level.Level;

/**
 * Port of 1.12.2 EntityGiantBrainyZombie: grows and gets stronger with every hit it takes.
 * sic: 1.12 also had up to twelve rotten flesh for it, but only ever dropped the loot of a zombie.
 */
public class EntityGiantBrainyZombie extends EntityBrainyZombie {
    private static final EntityDataAccessor<Float> ANGER = SynchedEntityData.defineId(EntityGiantBrainyZombie.class, EntityDataSerializers.FLOAT);

    public EntityGiantBrainyZombie(EntityType<? extends EntityGiantBrainyZombie> type, Level level) {
        super(type, level);
        this.xpReward = 15;
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.4F));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityBrainyZombie.createAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ATTACK_DAMAGE, 7.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(ANGER, 0.0F);
    }

    /** From 0 to 2. It calms down to 1 only. */
    public float getAnger() {
        return this.entityData.get(ANGER);
    }

    public void setAnger(float anger) {
        this.entityData.set(ANGER, anger);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (ANGER.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (this.getAnger() > 1.0F) {
                this.setAnger(this.getAnger() - 0.002F);
            }
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.0F + (this.getAnger() - 1.0F) * 5.0F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        this.setAnger(Math.min(2.0F, this.getAnger() + 0.1F));
        return super.hurtServer(level, source, damage);
    }

    /** sic: it only got bigger to touch once its anger was over 1, but looked bigger and saw from higher all along. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        float anger = this.getAnger();
        EntityDimensions size = anger > 0.997F ? EntityDimensions.scalable(0.6F + anger * 0.6F, 1.95F + anger * 1.95F) : super.getDefaultDimensions(pose);
        return size.withEyeHeight(1.74F + anger * 1.74F - (this.isBaby() ? 0.81F : 0.0F));
    }
}
