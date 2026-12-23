package thaumcraft.common.entities.projectile;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityEldritchOrb: bursts among the living and leaves them weak. */
public class EntityEldritchOrb extends ThrowableProjectile {
    public EntityEldritchOrb(EntityType<? extends EntityEldritchOrb> type, Level level) {
        super(type, level);
    }

    /**
     * @param right the hand it comes from
     * @param below how far under the eyes
     */
    public EntityEldritchOrb(Level level, LivingEntity thrower, boolean right, double below) {
        super(ModEntities.ELDRITCH_ORB.get(), level);
        float side = (thrower.getYRot() + (right ? 90.0F : 180.0F)) % 360.0F * Mth.DEG_TO_RAD;
        this.setPos(thrower.getX() - Mth.cos(side) * 0.5F, thrower.getEyeY() - 0.1 - below, thrower.getZ() - Mth.sin(side) * 0.5F);
        this.setOwner(thrower);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {}

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 100) {
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(this.level() instanceof ServerLevel level) || !(this.getOwner() instanceof LivingEntity thrower)) {
            return;
        }
        float damage = (float) thrower.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.666F;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.0), e -> e != thrower && !e.is(EntityTypeTags.UNDEAD))) {
            victim.hurtServer(level, this.damageSources().indirectMagic(this, thrower), damage);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
        }
        this.playSound(SoundEvents.LAVA_EXTINGUISH, 0.5F, 2.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.8F);
        this.discard();
    }
}
