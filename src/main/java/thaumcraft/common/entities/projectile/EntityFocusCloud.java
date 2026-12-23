package thaumcraft.common.entities.projectile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityFocusCloud: lingers, and works the rest of a focus on all that is in it. Drawn only by its particles. */
public class EntityFocusCloud extends Entity implements IEntityWithComplexSpawn {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(EntityFocusCloud.class, EntityDataSerializers.FLOAT);
    /** Ticks until a block or a creature is struck again, by any cloud. */
    private static final int REST = 40;
    /** By GlobalPos or UUID. */
    private static final Map<Object, Long> RESTING = new HashMap<>();

    private FocusPackage focusPackage = new FocusPackage();
    private int duration;
    private FocusEffect @Nullable [] effects;

    public EntityFocusCloud(EntityType<? extends EntityFocusCloud> type, Level level) {
        super(type, level);
    }

    /** @param duration in seconds */
    public EntityFocusCloud(FocusPackage pack, Trajectory trajectory, float radius, int duration) {
        super(ModEntities.FOCUS_CLOUD.get(), pack.world);
        this.focusPackage = pack;
        this.duration = duration;
        this.entityData.set(RADIUS, radius);
        this.setPos(trajectory.source());
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    public int getDuration() {
        return this.duration;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(RADIUS, 0.5F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (RADIUS.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.getRadius() * 2.0F, 0.5F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            LivingEntity owner = this.focusPackage.getCaster();
            if (this.tickCount > this.duration * 20 || owner == null) {
                this.discard();
            } else if (this.tickCount % 5 == 0) {
                this.strike(level, owner);
            }
        } else {
            this.animate();
        }
    }

    private void strike(ServerLevel level, LivingEntity owner) {
        float radius = this.getRadius();
        Vec3 from = this.position();
        List<Trajectory> trajectories = new ArrayList<>();
        List<HitResult> targets = new ArrayList<>();
        long now = level.getGameTime();
        RESTING.values().removeIf(until -> until <= now || until > now + REST);
        for (Entity entity : level.getEntities(this, new AABB(from, from).inflate(radius))) {
            if (entity instanceof EntityFocusCloud) {
                entity.move(MoverType.SELF, entity.position().subtract(from).scale(0.02));
            }
            // 1.12 looked for the wrong kind of number, so it never spared them
            if (entity instanceof LivingEntity && RESTING.putIfAbsent(entity.getUUID(), now + REST) == null) {
                Vec3 middle = entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0);
                targets.add(new EntityHitResult(entity, middle));
                trajectories.add(new Trajectory(from, middle.subtract(from)));
            }
        }
        for (int i = 0; i < radius; i++) {
            Vec3 way = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize();
            BlockHitResult hit = level.clip(new ClipContext(from, from.add(way.scale(radius)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS
                    && RESTING.putIfAbsent(GlobalPos.of(level.dimension(), hit.getBlockPos().immutable()), now + REST) == null) {
                targets.add(hit);
                trajectories.add(new Trajectory(from, way));
            }
        }
        if (!targets.isEmpty()) {
            ServerTasks.schedule(level, 0, () -> FocusEngine.runFocusPackage(this.focusPackage.copy(owner),
                    trajectories.toArray(Trajectory[]::new), targets.toArray(HitResult[]::new)));
        }
    }

    private void animate() {
        if (this.effects == null) {
            this.effects = this.focusPackage.getFocusEffects();
        }
        float radius = this.getRadius();
        for (int i = 0; i < radius && this.effects.length > 0; i++) {
            FocusEffect effect = this.effects[this.random.nextInt(this.effects.length)];
            Vec3 at = this.position().add(this.stray(radius / 2.0 * 0.85));
            Vec3 motion = this.stray(0.01);
            FXDispatcher.INSTANCE.drawFocusCloudParticle(at.x, at.y, at.z, motion.x, motion.y, motion.z, FocusEngine.getElementColor(effect.getKey()));
            at = this.position().add(this.stray(radius / 2.0));
            motion = this.stray(0.01);
            effect.renderParticleFX(this.level(), at.x, at.y, at.z, motion.x, motion.y, motion.z);
        }
    }

    private Vec3 stray(double spread) {
        return new Vec3(this.random.nextGaussian() * spread, this.random.nextGaussian() * spread, this.random.nextGaussian() * spread);
    }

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
        output.putInt("age", this.tickCount);
        output.putInt("duration", this.duration);
        output.putFloat("radius", this.getRadius());
        output.store("pack", CompoundTag.CODEC, this.focusPackage.serialize());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.tickCount = input.getIntOr("age", 0);
        this.duration = input.getIntOr("duration", 0);
        this.entityData.set(RADIUS, input.getFloatOr("radius", 0.5F));
        input.read("pack", CompoundTag.CODEC).ifPresent(this::readPackage);
    }
}
