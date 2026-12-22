package thaumcraft.common.entities.projectile;

import java.util.Comparator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityFocusProjectile: carries the rest of a focus to what it hits. Drawn only by its particles. */
public class EntityFocusProjectile extends ThrowableProjectile implements IEntityWithComplexSpawn {
    public static final int BOUNCY = 1;
    public static final int SEEKING_HOSTILE = 2;
    public static final int SEEKING_FRIENDLY = 3;

    private static final EntityDataAccessor<Integer> SPECIAL = SynchedEntityData.defineId(EntityFocusProjectile.class, EntityDataSerializers.INT);

    private FocusPackage focusPackage = new FocusPackage();
    private @Nullable Entity target;
    private boolean firstParticle;
    private float lastRenderTick;
    private FocusEffect @Nullable [] effects;

    public EntityFocusProjectile(EntityType<? extends EntityFocusProjectile> type, Level level) {
        super(type, level);
    }

    public EntityFocusProjectile(FocusPackage pack, float speed, Trajectory trajectory, int special) {
        super(ModEntities.FOCUS_PROJECTILE.get(), pack.world);
        LivingEntity caster = pack.getCaster();
        Vec3 direction = trajectory.direction();
        this.setOwner(caster);
        this.focusPackage = pack;
        this.setPos(trajectory.source().add(direction.scale(caster.getBbWidth() * 2.1)));
        this.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
        this.setSpecial(special);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(SPECIAL, 0);
    }

    public int getSpecial() {
        return this.entityData.get(SPECIAL);
    }

    private void setSpecial(int special) {
        this.entityData.set(SPECIAL, special);
    }

    @Override
    protected double getDefaultGravity() {
        return this.getSpecial() > BOUNCY ? 0.005 : 0.01;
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
        output.store("pack", CompoundTag.CODEC, this.focusPackage.serialize());
        output.putInt("special", this.getSpecial());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setSpecial(input.getIntOr("special", 0));
        input.read("pack", CompoundTag.CODEC).ifPresent(this::readPackage);
    }

    @Override
    protected void onHit(HitResult hit) {
        if (hit instanceof BlockHitResult block && this.getSpecial() == BOUNCY) {
            this.bounce(block);
        } else if (this.level() instanceof ServerLevel level) {
            HitResult target = hit instanceof EntityHitResult entity ? new EntityHitResult(entity.getEntity(), this.position()) : hit;
            Trajectory trajectory = new Trajectory(this.oldPosition(), this.getDeltaMovement().normalize());
            if (!this.focusPackage.nodes.isEmpty()) {
                ServerTasks.schedule(level, 0, () -> FocusEngine.runFocusPackage(this.focusPackage, new Trajectory[] {trajectory}, new HitResult[] {target}));
            }
            this.discard();
        }
    }

    /** From where the tick began, as in 1.12, not from the wall. */
    private void bounce(BlockHitResult hit) {
        Vec3 before = this.getDeltaMovement();
        Vec3 after = switch (hit.getDirection().getAxis()) {
            case X -> before.multiply(-1.0, 1.0, 1.0);
            case Y -> before.multiply(1.0, -0.9, 1.0);
            case Z -> before.multiply(1.0, 1.0, -1.0);
        };
        after = after.scale(0.9);
        this.setDeltaMovement(after);
        this.setPos(this.oldPosition().subtract(before).subtract(after.normalize().scale(0.05)).add(after));
        if (!this.level().isClientSide()) {
            this.playSound(SoundEvents.LEAD_TIED, 0.25F, 1.0F);
            if (after.length() < 0.2) {
                this.discard();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 1200 || !this.level().isClientSide() && this.getOwner() == null) {
            this.discard();
        }
        this.firstParticle = true;
        boolean look = this.tickCount % 5 == 0;
        if (this.target == null && look && this.getSpecial() > BOUNCY) {
            boolean friendly = this.getSpecial() == SEEKING_FRIENDLY;
            this.target = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(16.0),
                    e -> this.sees(e) && EntityUtils.isFriendly(this.getOwner(), e) == friendly)
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        }
        if (this.target != null) {
            Vec3 way = new Vec3(this.target.getX() - this.getX(), this.target.getBoundingBox().minY + this.target.getBbHeight() * 0.6 - this.getY(),
                    this.target.getZ() - this.getZ()).normalize();
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.normalize().add(way.scale(0.275)).normalize().scale(motion.length()));
            if (look && !this.sees(this.target)) {
                this.target = null;
            }
        }
    }

    private boolean sees(Entity entity) {
        return entity.isAlive() && EntityUtils.isVisibleTo(1.75F, this, entity, 16.0F) && EntityUtils.canEntityBeSeen(this, entity);
    }

    @Override
    public Vec3 getLookAngle() {
        return this.getDeltaMovement().normalize();
    }

    /** Client: called for each frame, but not more than five times a tick. */
    public void renderParticle(float partial) {
        float since = partial - this.lastRenderTick;
        if ((since < 0.0F ? since + 1.0F : since) <= 0.2F) {
            return;
        }
        this.lastRenderTick = partial;
        if (this.effects == null) {
            this.effects = this.focusPackage.getFocusEffects();
        }
        if (this.effects.length == 0) {
            return;
        }
        FocusEffect effect = this.effects[this.random.nextInt(this.effects.length)];
        Vec3 at = this.getPosition(partial).add(0.0, this.getBbHeight() / 2.0F, 0.0);
        FXDispatcher.INSTANCE.drawFireMote((float) at.x, (float) at.y, (float) at.z, 0.0125F * (this.random.nextFloat() - 0.5F),
                0.0125F * (this.random.nextFloat() - 0.5F), 0.0125F * (this.random.nextFloat() - 0.5F),
                FocusEngine.getElementColor(effect.getKey()), 0.5F, 7.0F);
        if (this.firstParticle) {
            this.firstParticle = false;
            effect.renderParticleFX(this.level(), at.x + this.random.nextGaussian() * 0.1F, at.y + this.random.nextGaussian() * 0.1F,
                    at.z + this.random.nextGaussian() * 0.1F, this.random.nextGaussian() * 0.01F, this.random.nextGaussian() * 0.01F,
                    this.random.nextGaussian() * 0.01F);
        }
    }
}
