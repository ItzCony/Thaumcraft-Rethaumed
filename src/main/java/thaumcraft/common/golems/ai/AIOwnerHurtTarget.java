package thaumcraft.common.golems.ai;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

/** Port of 1.12.2 AIOwnerHurtTarget: whoever the owner hurts has the construct against him. */
public class AIOwnerHurtTarget extends TargetGoal {
    private final EntityOwnedConstruct construct;
    private @Nullable LivingEntity enemy;
    private int timestamp;

    public AIOwnerHurtTarget(EntityOwnedConstruct construct) {
        super(construct, false);
        this.construct = construct;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = this.construct.getOwner();
        if (owner == null) {
            return false;
        }
        this.enemy = owner.getLastHurtMob();
        return owner.getLastHurtMobTimestamp() != this.timestamp && this.canAttack(this.enemy, TargetingConditions.DEFAULT);
    }

    @Override
    public void start() {
        this.mob.setTarget(this.enemy);
        LivingEntity owner = this.construct.getOwner();
        if (owner != null) {
            this.timestamp = owner.getLastHurtMobTimestamp();
        }
        super.start();
    }
}
