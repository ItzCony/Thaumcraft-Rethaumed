package thaumcraft.common.entities.projectile;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityGolemOrb: ball lightning that follows its target. */
public class EntityGolemOrb extends ThrowableProjectile implements IEntityWithComplexSpawn {
    private @Nullable LivingEntity target;
    /** Stronger, lasts longer. */
    public boolean red;

    public EntityGolemOrb(EntityType<? extends EntityGolemOrb> type, Level level) {
        super(type, level);
    }

    public EntityGolemOrb(Level level, LivingEntity thrower, LivingEntity target, boolean red) {
        super(ModEntities.GOLEM_ORB.get(), thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ(), level);
        this.setOwner(thrower);
        this.target = target;
        this.red = red;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {}

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (this.level() instanceof ServerLevel level && this.getOwner() instanceof LivingEntity thrower) {
            hit.getEntity().hurtServer(level, this.damageSources().indirectMagic(this, thrower),
                    (float) thrower.getAttributeValue(Attributes.ATTACK_DAMAGE) * (this.red ? 1.0F : 0.6F));
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        this.playSound(ModSounds.SHOCK.get(), 1.0F, this.pitch());
        if (this.level().isClientSide()) {
            FXDispatcher.INSTANCE.burst(this.getX(), this.getY(), this.getZ(), 1.0F);
        }
        this.discard();
    }

    private float pitch() {
        return 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > (this.red ? 240 : 160)) {
            this.discard();
        }
        if (this.target != null) {
            Vec3 way = this.target.position().add(0.0, this.target.getBbHeight() * 0.6, 0.0).subtract(this.position());
            Vec3 motion = this.getDeltaMovement().add(way.scale(0.2 / Math.max(this.distanceToSqr(this.target), 1.0E-4)));
            this.setDeltaMovement(Mth.clamp(motion.x, -0.25, 0.25), Mth.clamp(motion.y, -0.25, 0.25), Mth.clamp(motion.z, -0.25, 0.25));
        }
    }

    /** Whoever hits it sends it where he looks. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableToBase(source) || source.getEntity() == null) {
            return false;
        }
        this.setDeltaMovement(source.getEntity().getLookAngle().scale(0.9));
        this.playSound(ModSounds.ZAP.get(), 1.0F, this.pitch());
        return true;
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buf) {
        buf.writeInt(this.target == null ? -1 : this.target.getId());
        buf.writeBoolean(this.red);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buf) {
        this.target = this.level().getEntity(buf.readInt()) instanceof LivingEntity living ? living : null;
        this.red = buf.readBoolean();
    }
}
