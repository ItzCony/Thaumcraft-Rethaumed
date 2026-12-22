package thaumcraft.common.entities.monster;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.entities.IEldritchMob;

/** Port of 1.12.2 EntityMindSpider: comes with warp. Some are not there at all, and only who has gone mad sees them. */
public class EntityMindSpider extends Spider implements IEldritchMob {
    private static final EntityDataAccessor<Boolean> HARMLESS = SynchedEntityData.defineId(EntityMindSpider.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> VIEWER = SynchedEntityData.defineId(EntityMindSpider.class, EntityDataSerializers.STRING);
    private int lifeSpan = Integer.MAX_VALUE;

    public EntityMindSpider(EntityType<? extends EntityMindSpider> type, Level level) {
        super(type, level);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 1.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(HARMLESS, false);
        entityData.define(VIEWER, "");
    }

    /** Name of the only player who sees it; empty when everybody does. */
    public String getViewer() {
        return this.entityData.get(VIEWER);
    }

    public void setViewer(String player) {
        this.entityData.set(VIEWER, player);
    }

    public boolean isHarmless() {
        return this.entityData.get(HARMLESS);
    }

    public void setHarmless(boolean harmless) {
        if (harmless) {
            this.lifeSpan = 1200;
        }
        this.entityData.set(HARMLESS, harmless);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount > this.lifeSpan) {
            this.discard();
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return !this.isHarmless() && super.doHurtTarget(level, target);
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return this.isHarmless() ? 0 : super.getBaseExperienceReward(level);
    }

    /** No riders and no effects, unlike other spiders. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        return groupData;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("harmless", this.isHarmless());
        output.putString("viewer", this.getViewer());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setHarmless(input.getBooleanOr("harmless", false));
        this.setViewer(input.getStringOr("viewer", ""));
    }

    @Override
    public float getVoicePitch() {
        return 0.7F;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }
}
