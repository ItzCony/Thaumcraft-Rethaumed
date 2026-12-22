package thaumcraft.common.entities.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityThaumicSlime: comes out of flux goo, grows in it, and spits parts of itself at players. */
public class EntityThaumicSlime extends Slime implements ITaintedMob {
    /** Drips for as long; on the client. The server never counted it down, so the longer reach of one just spat stays. */
    private int launched = 10;
    private int spitCounter = 100;

    public EntityThaumicSlime(EntityType<? extends EntityThaumicSlime> type, Level level) {
        super(type, level);
        this.setSize(1 << 1 + this.random.nextInt(3), true);
    }

    /** One that is spat from another at a target. */
    private EntityThaumicSlime(Level level, LivingEntity from, LivingEntity at) {
        this(ModEntities.THAUM_SLIME.get(), level);
        this.setSize(1, true);
        double y = from.getBoundingBox().getCenter().y;
        double dx = at.getX() - from.getX();
        double dy = at.getBoundingBox().minY + at.getBbHeight() / 3.0F - y;
        double dz = at.getZ() - from.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        this.setPos(from.getX(), y, from.getZ());
        if (flat >= 1.0E-7) {
            this.setPos(from.getX() + dx / flat, y, from.getZ() + dz / flat);
            this.shoot(new Vec3(dx, dy + flat * 0.2F, dz), 1.5, 1.0);
        }
    }

    private void shoot(Vec3 way, double power, double spread) {
        Vec3 motion = way.normalize().add(this.random.nextGaussian() * 0.0075F * spread, this.random.nextGaussian() * 0.0075F * spread,
                this.random.nextGaussian() * 0.0075F * spread).scale(power);
        this.setDeltaMovement(motion);
        this.setYRot((float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG));
        this.setXRot((float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    public void setSize(int size, boolean updateHealth) {
        super.setSize(size, updateHealth);
        this.xpReward = size + 2;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (this.launched > 0) {
                this.launched--;
                this.drip(this.launched + 1);
            }
            return;
        }
        Player player = this.isRemoved() ? null : this.level().getNearestPlayer(this, 16.0);
        if (player == null) {
            return;
        }
        if (this.spitCounter > 0) {
            this.spitCounter--;
        }
        this.lookAt(player, 10.0F, 20.0F);
        if (this.distanceTo(player) > 4.0F && this.spitCounter <= 0 && this.getSize() > 2) {
            this.spitCounter = 101;
            this.level().addFreshEntity(new EntityThaumicSlime(this.level(), this, player));
            this.playSound(ModSounds.GORE.get(), 1.0F, this.lowPitch());
            this.setSize(this.getSize() - 1, true);
        }
    }

    private void drip(int times) {
        for (int i = 0; i < this.getSize() * times; i++) {
            FXDispatcher.INSTANCE.slimeJumpFX(this, this.getSize());
        }
    }

    private float lowPitch() {
        return ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) * 0.8F;
    }

    /** Called when it lands. The sound of 1.12 was that of a jump, and lower than the one that vanilla plays next. */
    @Override
    protected boolean spawnCustomParticles() {
        if (this.level().isClientSide()) {
            this.drip(2);
        }
        this.playSound(this.getJumpSound(), this.getSoundVolume(), this.lowPitch());
        return true;
    }

    @Override
    protected SoundEvent getSquishSound() {
        return SoundEvents.EMPTY;
    }

    /** Falls apart into as many of the smallest as it was large. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        int size = this.getSize();
        if (this.level() instanceof ServerLevel level && size > 1 && this.isDeadOrDying()) {
            for (int i = 0; i < size; i++) {
                EntityThaumicSlime part = new EntityThaumicSlime(ModEntities.THAUM_SLIME.get(), level);
                part.setSize(1, true);
                part.snapTo(this.getX() + (i % 2 - 0.5F) * size / 4.0F, this.getY() + 0.5, this.getZ() + (i / 2 - 0.5F) * size / 4.0F,
                        this.random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(part);
            }
            this.setSize(1, false); // so that it does not also split the vanilla way
        }
        super.remove(reason);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return false;
    }

    @Override
    protected float getAttackDamage() {
        return this.getSize() + 1;
    }

    @Override
    protected boolean isDealsDamage() {
        return this.isEffectiveAi();
    }

    @Override
    protected void dealDamage(LivingEntity target) {
        double reach = 0.6 * (this.getSize() + 2);
        if (this.level() instanceof ServerLevel level && this.isAlive() && this.hasLineOfSight(target) && this.distanceToSqr(target) < reach * reach) {
            DamageSource source = this.damageSources().mobAttack(this);
            if (target.hurtServer(level, source, this.getAttackDamage())) {
                this.playSound(SoundEvents.SLIME_ATTACK, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
                EnchantmentHelper.doPostAttackEffects(level, target, source);
            }
        }
    }
}
