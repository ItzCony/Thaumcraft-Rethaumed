package thaumcraft.common.entities.projectile;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModParticles;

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
                int color = ARGB.colorFromFloat(1.0F, this.random.nextFloat() * 0.2F, this.random.nextFloat() * 0.1F, this.random.nextFloat() * 0.1F);
                level.addParticle(ColorParticleOption.create(ModParticles.ALUMENTUM_TRAIL.get(), color),
                        Mth.lerp(coeff, this.xo, this.getX()), Mth.lerp(coeff, this.yo, this.getY()) + this.getBbHeight() / 2.0F,
                        Mth.lerp(coeff, this.zo, this.getZ()), 0.0125F * (this.random.nextFloat() - 0.5F),
                        0.0125F * (this.random.nextFloat() - 0.5F), 0.0125F * (this.random.nextFloat() - 0.5F));
            }

            level.addParticle(ModParticles.ALUMENTUM_SPARK.get(), this.getX() + this.random.nextGaussian() * 0.2,
                    this.getY() + this.random.nextGaussian() * 0.2, this.getZ() + this.random.nextGaussian() * 0.2, 0.0, 0.0, 0.0);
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
