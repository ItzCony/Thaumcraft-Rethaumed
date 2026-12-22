package thaumcraft.common.entities.monster.tainted;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 EntityTaintacle: only lives on taint. */
public class EntityTaintacle extends EntityTaintRooted {
    /** How wildly it swings; 3 after an attack. */
    public float flailIntensity = 1.0F;

    public EntityTaintacle(EntityType<? extends EntityTaintacle> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return level.getDifficulty() != Difficulty.PEACEFUL && this.isOnTaint(this.blockPosition());
    }

    @Override
    protected void startAttackAnimation() {
        this.flailIntensity = 3.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount % 20 == 0) {
                if (!this.isOnTaint(this.blockPosition())) {
                    this.hurtServer(level, this.damageSources().starve(), 1.0F);
                }
                if (!(this instanceof EntityTaintacleSmall) && this.tickCount % 40 == 0 && this.getTarget() != null
                        && this.distanceToSqr(this.getTarget()) > 16.0) {
                    this.spawnTentacles(level, 256.0);
                }
            }
            return;
        }
        if (this.flailIntensity > 1.0F) {
            this.flailIntensity -= 0.01F;
        }
        if (this.tickCount < this.getBbHeight() * 10.0F && this.onGround()) {
            FXDispatcher.INSTANCE.tentacleAriseFX(this);
        }
    }
}
