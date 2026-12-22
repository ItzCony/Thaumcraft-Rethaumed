package thaumcraft.common.entities.projectile;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityFocusMine: falls, arms itself where it lands, and works the rest of a focus on who comes near. */
public class EntityFocusMine extends ThrowableProjectile implements IEntityWithComplexSpawn {
    private static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(EntityFocusMine.class, EntityDataSerializers.BOOLEAN);

    private FocusPackage focusPackage = new FocusPackage();
    private boolean friendly;
    /** Ticks from landing until it goes off. */
    public int counter = 40;
    private FocusEffect @Nullable [] effects;

    public EntityFocusMine(EntityType<? extends EntityFocusMine> type, Level level) {
        super(type, level);
    }

    /** @param friendly whether it waits for friends instead of enemies */
    public EntityFocusMine(FocusPackage pack, Trajectory trajectory, boolean friendly) {
        super(ModEntities.FOCUS_MINE.get(), pack.world);
        this.setOwner(pack.getCaster());
        this.focusPackage = pack;
        this.friendly = friendly;
        this.setPos(trajectory.source());
        Vec3 direction = trajectory.direction();
        this.shoot(direction.x, direction.y, direction.z, 0.0F, 0.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(ARMED, false);
    }

    public boolean isArmed() {
        return this.entityData.get(ARMED);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.01;
    }

    @Override
    protected void onHit(HitResult hit) {
        if (this.getOwner() != null) {
            this.entityData.set(ARMED, true);
        }
    }

    @Override
    public void tick() {
        Vec3 from = this.position();
        super.tick();
        // 1.12 did not stop at what it hit; it is pushed out again and hovers there
        this.setPos(from.add(this.getDeltaMovement()));
        if (!this.level().noCollision(this)) {
            this.moveTowardsClosestSpace(this.getX(), this.getY(), this.getZ());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.25));
        }
        if (this.tickCount > 1200 || !this.level().isClientSide() && this.getOwner() == null) {
            this.discard();
        }
        if (!this.isAlive() || !this.isArmed()) {
            return;
        }
        if (this.counter > 0) {
            this.counter--;
        }
        if (this.counter <= 0 && this.tickCount % 5 == 0) {
            if (this.level() instanceof ServerLevel level) {
                this.goOff(level);
            } else {
                this.animate();
            }
        }
    }

    private void goOff(ServerLevel level) {
        LivingEntity caster = this.focusPackage.getCaster();
        if (caster == null) {
            return;
        }
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(1.0),
                e -> e.isAlive() && EntityUtils.isFriendly(caster, e) == this.friendly);
        int delay = 0;
        for (LivingEntity target : near) {
            Vec3 way = middle(target).subtract(this.position()).normalize();
            ServerTasks.schedule(level, delay++, () -> FocusEngine.runFocusPackage(this.focusPackage.copy(caster),
                    new Trajectory[] {new Trajectory(this.position(), way)}, new HitResult[] {new EntityHitResult(target, middle(target))}));
        }
        if (delay > 0) {
            this.discard();
        }
    }

    private static Vec3 middle(Entity entity) {
        return entity.position().add(0.0, entity.getBbHeight() / 2.0F, 0.0);
    }

    private void animate() {
        if (this.effects == null) {
            this.effects = this.focusPackage.getFocusEffects();
        }
        if (this.effects.length > 0) {
            this.effects[this.random.nextInt(this.effects.length)].renderParticleFX(this.level(), this.getX() + this.random.nextGaussian() * 0.1,
                    this.getY() + this.random.nextGaussian() * 0.1, this.getZ() + this.random.nextGaussian() * 0.1,
                    this.random.nextGaussian() * 0.01, this.random.nextGaussian() * 0.01, this.random.nextGaussian() * 0.01);
        }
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
        super.addAdditionalSaveData(output);
        output.putBoolean("armed", this.isArmed());
        output.store("pack", CompoundTag.CODEC, this.focusPackage.serialize());
        output.putBoolean("friendly", this.friendly);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.friendly = input.getBooleanOr("friendly", false);
        this.entityData.set(ARMED, input.getBooleanOr("armed", false));
        if (this.isArmed()) {
            this.counter = 0;
        }
        input.read("pack", CompoundTag.CODEC).ifPresent(this::readPackage);
    }
}
