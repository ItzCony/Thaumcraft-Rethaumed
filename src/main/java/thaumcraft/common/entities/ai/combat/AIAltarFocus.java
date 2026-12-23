package thaumcraft.common.entities.ai.combat;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.entities.monster.cult.EntityCultistCleric;

/** Port of 1.12.2 AIAltarFocus: a cleric in the middle of a ritual does nothing else. */
public class AIAltarFocus extends Goal {
    private final EntityCultistCleric cleric;

    public AIAltarFocus(EntityCultistCleric cleric) {
        this.cleric = cleric;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return this.cleric.isRitualist() && this.cleric.hasHome();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** sic: 1.12 looked for a block at the home of the cleric that it never registered, so no ritual lasts longer than this. */
    @Override
    public void tick() {
        if (this.cleric.tickCount % 40 == 0) {
            this.cleric.setRitualist(false);
        }
    }
}
