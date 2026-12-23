package thaumcraft.common.entities.monster.tainted;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** What 1.12.2 EntityTaintSeed and EntityTaintacle have in common: they can not move, and send small tentacles after who is far away. */
public abstract class EntityTaintRooted extends Monster implements ITaintedMob {
    private static final byte ATTACK = 16;

    protected EntityTaintRooted(EntityType<? extends EntityTaintRooted> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof ITaintedMob) && super.canAttack(target);
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return other instanceof ITaintedMob || super.considersEntityAsAlly(other);
    }

    /** The reach of 1.12, twice the width of the mob: these can not come closer. */
    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return this.distanceToSqr(target.getX(), target.getBoundingBox().minY, target.getZ()) <= Math.pow(this.getBbWidth() * 2.0, 2.0) + target.getBbWidth();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, ATTACK);
        this.playSound(ModSounds.TENTACLE.get(), this.getSoundVolume(), this.getVoicePitch());
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK) {
            this.startAttackAnimation();
        } else {
            super.handleEntityEvent(id);
        }
    }

    protected abstract void startAttackAnimation();

    protected boolean isOnTaint(BlockPos pos) {
        return TaintHelper.isTaint(this.level().getBlockState(pos)) || TaintHelper.isTaint(this.level().getBlockState(pos.below()));
    }

    /** @param range squared */
    protected void spawnTentacles(ServerLevel level, double range) {
        LivingEntity target = this.getTarget();
        if (target == null || this.distanceToSqr(target) >= range || !this.getSensing().hasLineOfSight(target)) {
            return;
        }
        BlockPos pos = target.blockPosition();
        boolean eldritch = level.getBiome(pos).is(BiomeHandler.ELDRITCH);
        if (eldritch || this.isOnTaint(pos)) {
            EntityTaintacleSmall small = new EntityTaintacleSmall(ModEntities.TAINTACLE_TINY.get(), level);
            small.snapTo(target.getX() + this.random.nextFloat() - this.random.nextFloat(), target.getY(),
                    target.getZ() + this.random.nextFloat() - this.random.nextFloat(), 0.0F, 0.0F);
            level.addFreshEntity(small);
            this.playSound(ModSounds.TENTACLE.get(), this.getSoundVolume(), this.getVoicePitch());
            if (eldritch && level.isEmptyBlock(pos) && TaintHelper.isAdjacentToSolidBlock(level, pos)) {
                level.setBlockAndUpdate(pos, BlockTaintFibre.stateAt(level, pos));
            }
        }
    }

    @Override
    public void move(MoverType type, Vec3 delta) {
        super.move(type, new Vec3(0.0, Math.min(delta.y, 0.0), 0.0));
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHORUS_FLOWER_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TENTACLE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TENTACLE.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.3F - this.getBbHeight() / 10.0F;
    }

    @Override
    protected float getSoundVolume() {
        return this.getBbHeight() / 8.0F;
    }
}
