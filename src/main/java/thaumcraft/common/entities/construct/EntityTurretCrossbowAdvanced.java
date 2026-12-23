package thaumcraft.common.entities.construct;

import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.scores.Team;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.golems.seals.SealGuard;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 EntityTurretCrossbowAdvanced: its owner says what it shoots at. */
public class EntityTurretCrossbowAdvanced extends EntityTurretCrossbow {
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(EntityTurretCrossbowAdvanced.class, EntityDataSerializers.BYTE);
    private static final int ANIMAL = 1;
    private static final int MOB = 2;
    private static final int PLAYER = 4;
    private static final int FRIENDLY = 8;

    public EntityTurretCrossbowAdvanced(EntityType<? extends EntityTurretCrossbowAdvanced> type, Level level) {
        super(type, level, ModItems.TURRET_ADVANCED, 20.0 * 15.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FLAGS, (byte) MOB);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 0.0, 20, 40, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new ChosenTargetGoal(this));
    }

    @Override
    public int getArmorValue() {
        return 8;
    }

    @Override
    public int getSlotX() {
        return 42;
    }

    // ------------------------------------------------------------------ targets

    /** @param button from 0: animals, monsters, players, friends */
    public boolean isTargeting(int button) {
        return (this.entityData.get(FLAGS) & 1 << button) != 0;
    }

    public void toggle(int button) {
        this.entityData.set(FLAGS, (byte) (this.entityData.get(FLAGS) ^ 1 << button));
        this.setTarget(null);
    }

    private boolean has(int flag) {
        return (this.entityData.get(FLAGS) & flag) != 0;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        boolean wanted = target instanceof Enemy ? this.has(MOB) : target instanceof Player ? this.has(PLAYER) : this.has(ANIMAL) && SealGuard.isAnimal(target);
        return wanted && super.canAttack(target);
    }

    private boolean isPvpAllowed() {
        return !(this.level() instanceof ServerLevel level) || level.isPvpAllowed();
    }

    /** 1.12 forgot friends at once, even when it was told to shoot at them. */
    @Override
    protected boolean spares(LivingEntity target) {
        return this.has(FRIENDLY) ? target instanceof Player && target != this.getOwner() && !this.isPvpAllowed() : super.spares(target);
    }

    @Override
    protected void serverTick(ServerLevel level, @Nullable BlockState rail) {
        super.serverTick(level, rail);
        if (this.has(PLAYER) && !this.has(FRIENDLY) && !this.isPvpAllowed()) {
            this.toggle(2);
        }
    }

    /** 1.12 isGoodTarget, without the line of sight. */
    private boolean isValidTarget(LivingEntity target) {
        if (target == this || !target.isAlive() || !this.canAttack(target) || this.spares(target)) {
            return false;
        }
        Team team = this.getTeam();
        EntityReference<LivingEntity> owner = this.getOwnerReference();
        boolean ours = target == this.getOwner() || owner != null && target instanceof OwnableEntity pet && owner.equals(pet.getOwnerReference());
        return this.has(FRIENDLY) ? (ours || target instanceof Player) && (team == null || team == target.getTeam())
                : !ours && (team == null || team != target.getTeam());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putByte("targets", this.entityData.get(FLAGS));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(FLAGS, input.getByteOr("targets", (byte) MOB));
    }

    /** The vanilla goal never goes for friends. */
    private static class ChosenTargetGoal extends NearestValidTargetGoal<LivingEntity> {
        private final EntityTurretCrossbowAdvanced turret;
        private int unseen;

        private ChosenTargetGoal(EntityTurretCrossbowAdvanced turret) {
            super(turret, LivingEntity.class, null);
            this.turret = turret;
        }

        @Override
        protected void findTarget() {
            double range = this.getFollowDistance();
            this.target = this.turret.level().getEntitiesOfClass(LivingEntity.class, this.getTargetSearchArea(range), target -> this.turret.isValidTarget(target)
                            && this.turret.distanceTo(target) <= range * target.getVisibilityPercent(this.turret) && this.turret.getSensing().hasLineOfSight(target))
                    .stream().min(Comparator.comparingDouble(this.turret::distanceToSqr)).orElse(null);
        }

        @Override
        public void start() {
            super.start();
            this.unseen = 0;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = this.turret.getTarget();
            if (target == null || !this.turret.isValidTarget(target) || this.turret.distanceTo(target) > this.getFollowDistance()) {
                return false;
            }
            this.unseen = this.turret.getSensing().hasLineOfSight(target) ? 0 : this.unseen + 1;
            return this.unseen <= reducedTickDelay(60);
        }
    }
}
