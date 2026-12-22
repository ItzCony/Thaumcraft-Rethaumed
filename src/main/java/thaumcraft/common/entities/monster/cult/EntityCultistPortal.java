package thaumcraft.common.entities.monster.cult;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** What both portals of the Crimson Cult have in common in 1.12.2: they stand still, bring cultists and burst in the end. */
public abstract class EntityCultistPortal extends Monster {
    protected static final byte PULSE = 16;
    /** Ticks until something comes through. */
    protected int stagecounter;
    /** Counts down on the client after something came. */
    public int pulse;
    private final float touch;
    private final float explosion;

    protected EntityCultistPortal(EntityType<? extends EntityCultistPortal> type, Level level, int stagecounter, float touch, float explosion) {
        super(type, level);
        this.stagecounter = stagecounter;
        this.touch = touch;
        this.explosion = explosion;
    }

    protected static AttributeSupplier.Builder createPortalAttributes(double health, double armor) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ARMOR, armor)
                .add(Attributes.ATTACK_DAMAGE, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    protected abstract void serverTick(ServerLevel level);

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            this.serverTick(level);
        }
        if (this.pulse > 0) {
            this.pulse--;
        }
    }

    protected int cultistsAround() {
        return this.level().getEntitiesOfClass(EntityCultist.class, new AABB(this.position(), this.position()).inflate(32.0)).size();
    }

    protected Mob minion() {
        return (this.random.nextFloat() > 0.33 ? ModEntities.CULTIST_KNIGHT : ModEntities.CULTIST_CLERIC).get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
    }

    /** @param stays whether it does not go far from here */
    protected void bring(ServerLevel level, Mob cultist, boolean stays) {
        cultist.setPos(this.getX() + this.random.nextFloat() - this.random.nextFloat(), this.getY() + 0.25,
                this.getZ() + this.random.nextFloat() - this.random.nextFloat());
        EventHooks.finalizeMobSpawn(cultist, level, level.getCurrentDifficultyAt(cultist.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
        if (stays) {
            cultist.setHomeTo(this.blockPosition(), 32);
        }
        level.addFreshEntity(cultist);
        cultist.spawnAnim();
        cultist.playSound(ModSounds.WANDFAIL.get(), 1.0F, 1.0F);
    }

    /** What it brings takes something out of it. */
    protected void wear(ServerLevel level) {
        this.hurtServer(level, this.damageSources().fellOutOfWorld(), 5 + this.random.nextInt(5));
    }

    /** 1.12 onLivingUpdate: it does nothing that living things do. */
    @Override
    public void aiStep() {}

    @Override
    public void move(MoverType type, Vec3 movement) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public void playerTouch(Player player) {
        if (this.level() instanceof ServerLevel level && this.distanceToSqr(player) < 3.0
                && player.hurtServer(level, this.damageSources().indirectMagic(this, this), this.touch)) {
            this.playSound(ModSounds.ZAP.get(), 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.1F + 1.0F);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide()) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), this.explosion, false, Level.ExplosionInteraction.NONE);
        }
        super.die(source);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == PULSE) {
            this.pulse = 10;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }

    @Override
    protected float getSoundVolume() {
        return 0.75F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 540;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.MONOLITH.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ZAP.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHOCK.get();
    }
}
