package thaumcraft.common.entities.monster.cult;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityCultistPortalLesser: wakes up when someone comes near, and wears itself out bringing cultists. */
public class EntityCultistPortalLesser extends EntityCultistPortal {
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(EntityCultistPortalLesser.class, EntityDataSerializers.BOOLEAN);
    public int activeCounter;

    public EntityCultistPortalLesser(EntityType<? extends EntityCultistPortalLesser> type, Level level) {
        super(type, level, 100, 4.0F, 1.5F);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPortalAttributes(100.0, 4.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(ACTIVE, false);
    }

    public boolean isActive() {
        return this.entityData.get(ACTIVE);
    }

    public void setActive(boolean active) {
        this.entityData.set(ACTIVE, active);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isActive()) {
            this.activeCounter++;
        }
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (!this.isActive()) {
            if (this.tickCount % 10 == 0 && level.getNearestPlayer(this, 32.0) != null) {
                this.setActive(true);
                this.playSound(ModSounds.CRAFTSTART.get(), 1.0F, 1.0F);
            }
        } else if (this.stagecounter-- <= 0) {
            Player player = level.getNearestPlayer(this, 32.0);
            if (player != null && this.hasLineOfSight(player)) {
                int most = switch (level.getDifficulty()) {
                    case HARD -> 6;
                    case NORMAL -> 4;
                    default -> 2;
                };
                if (level.getEntitiesOfClass(EntityCultist.class, this.getBoundingBox().inflate(32.0)).size() < most) {
                    level.broadcastEntityEvent(this, PULSE);
                    this.bring(level, this.minion(), false);
                    this.wear(level);
                }
            }
            this.stagecounter = 50 + this.random.nextInt(50);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("active", this.isActive());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setActive(input.getBooleanOr("active", false));
    }
}
