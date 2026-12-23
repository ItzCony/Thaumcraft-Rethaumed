package thaumcraft.common.entities.projectile;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityGrapple: the globe of the grappler, which reels its thrower in once it has hit something. */
public class EntityGrapple extends ThrowableProjectile implements IEntityWithComplexSpawn {
    private static final byte PULL = 6;
    /** The globe that is out for each thrower, both by their entity id. Only the server uses it. */
    private static final Map<Integer, Integer> GRAPPLES = new HashMap<>();

    private InteractionHand hand = InteractionHand.MAIN_HAND;
    /** Whoever threw it, for good: a player that comes back from death is somebody else. */
    private @Nullable LivingEntity thrower;
    /** The creature it holds on to; 1.12 only took the place where its feet were. Only the server knows. */
    private @Nullable Entity hooked;
    private boolean pulling;
    private boolean boosted;
    private boolean added;
    /** Client: how far the rope swings. */
    public float slack;

    public EntityGrapple(EntityType<? extends EntityGrapple> type, Level level) {
        super(type, level);
    }

    public EntityGrapple(Level level, LivingEntity thrower, InteractionHand hand) {
        super(ModEntities.GRAPPLE.get(), thrower.getX(), thrower.getEyeY() - 0.1F, thrower.getZ(), level);
        this.setOwner(thrower);
        this.hand = hand;
    }

    /** Server: whether the globe of this one is still out. */
    public static boolean isOut(Entity thrower) {
        return GRAPPLES.containsKey(thrower.getId());
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public boolean isPulling() {
        return this.pulling;
    }

    public @Nullable LivingEntity getThrower() {
        if (this.thrower == null && this.getOwner() instanceof LivingEntity owner) {
            this.thrower = owner;
        }
        return this.thrower;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {}

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(this.hand == InteractionHand.MAIN_HAND);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buf) {
        this.hand = buf.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    @Override
    protected double getDefaultGravity() {
        return this.pulling ? 0.0 : 0.03;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity thrower = this.getThrower();
        if (!this.pulling && this.isAlive() && (this.tickCount > 30 || thrower == null)) {
            this.letGo(thrower);
        }
        if (thrower == null) {
            return;
        }
        if (!this.level().isClientSide()) {
            this.replaceOther(thrower);
            if (this.hooked != null && this.hooked.isAlive()) {
                this.setPos(this.hooked.position().add(0.0, this.hooked.getBbHeight() / 2.0F, 0.0));
            }
        }
        if (this.pulling && this.isAlive()) {
            if (thrower.isShiftKeyDown()) {
                this.letGo(thrower);
            } else {
                this.pull(thrower);
            }
        }
        this.slack = this.pulling ? this.slack * 0.66F : this.slack + 0.02F;
    }

    private void letGo(@Nullable LivingEntity thrower) {
        if (thrower != null && !this.level().isClientSide()) {
            GRAPPLES.remove(thrower.getId());
        }
        this.discard();
    }

    /** Only the last globe of a thrower stays. */
    private void replaceOther(LivingEntity thrower) {
        if (this.isAlive() && !this.added) {
            Integer other = GRAPPLES.put(thrower.getId(), this.getId());
            if (other != null && other != this.getId() && this.level().getEntity(other) instanceof Entity old) {
                old.discard();
            }
            this.added = true;
        }
        Integer last = GRAPPLES.get(thrower.getId());
        if (last != null && last != this.getId()) {
            this.discard();
        }
    }

    private void pull(LivingEntity thrower) {
        if (thrower instanceof ServerPlayer player) {
            player.connection.resetFlyingTicks();
        }
        thrower.resetFallDistance();
        if (!thrower.canSimulateMovement()) {
            return; // players move on their client, and everybody else on the server
        }
        Vec3 way = this.position().subtract(thrower.position());
        double distance = way.length();
        way = way.scale(1.0 / (Math.max(1.0E-9, distance < 8.0 ? distance * (8.0 - distance) : distance) * 5.0));
        if (way.length() > 0.25) {
            way = way.normalize().scale(0.25);
        }
        thrower.setDeltaMovement(thrower.getDeltaMovement().add(way.x, way.y + 0.033 + (this.boosted ? 0.0 : 0.4F), way.z));
        this.boosted = true;
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!this.level().isClientSide()) {
            this.startPulling();
            this.setPos(hit.getLocation());
            this.hooked = hit instanceof EntityHitResult target ? target.getEntity() : null;
            this.level().broadcastEntityEvent(this, PULL);
        }
    }

    private void startPulling() {
        this.pulling = true;
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == PULL) {
            this.startPulling();
        } else {
            super.handleEntityEvent(id);
        }
    }
}
