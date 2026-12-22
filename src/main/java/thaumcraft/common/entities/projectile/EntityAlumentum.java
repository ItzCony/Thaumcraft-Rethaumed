package thaumcraft.common.entities.projectile;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityAlumentum: explodes on whatever it hits. Drawn only by its particles. */
public class EntityAlumentum extends ThrowableProjectile {
    public EntityAlumentum(EntityType<? extends EntityAlumentum> type, Level level) {
        super(type, level);
    }

    public EntityAlumentum(Level level, double x, double y, double z) {
        super(ModEntities.ALUMENTUM.get(), x, y, z, level);
    }

    public EntityAlumentum(Level level, LivingEntity owner) {
        this(level, owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {}

    /** The speed is fixed, whoever throws it. */
    @Override
    public void shoot(double xd, double yd, double zd, float pow, float uncertainty) {
        super.shoot(xd, yd, zd, 0.75F, uncertainty);
    }

    @Override
    public void tick() {
        super.tick();
        Level level = this.level();
        if (level.isClientSide()) {
            for (int i = 0; i < 3; i++) {
                double coeff = i / 3.0;
                FXDispatcher.INSTANCE.drawAlumentum((float) Mth.lerp(coeff, this.xo, this.getX()), (float) Mth.lerp(coeff, this.yo, this.getY()) + this.getBbHeight() / 2.0F,
                        (float) Mth.lerp(coeff, this.zo, this.getZ()), 0.0125F * (this.random.nextFloat() - 0.5F), 0.0125F * (this.random.nextFloat() - 0.5F),
                        0.0125F * (this.random.nextFloat() - 0.5F), this.random.nextFloat() * 0.2F, this.random.nextFloat() * 0.1F, this.random.nextFloat() * 0.1F, 0.5F, 4.0F);
                FXDispatcher.INSTANCE.drawGenericParticles(this.getX() + this.random.nextGaussian() * 0.2F, this.getY() + this.random.nextGaussian() * 0.2F,
                        this.getZ() + this.random.nextGaussian() * 0.2F, 0.0, 0.0, 0.0, 1.0F, 1.0F, 1.0F, 0.7F, false, 448, 8, 1, 8, 0, 0.3F, 0.0F, 1);
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!this.level().isClientSide()) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 1.1F, Level.ExplosionInteraction.TNT);
            this.discard();
        }
    }
}
