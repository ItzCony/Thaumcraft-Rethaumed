package thaumcraft.common.entities.ai.pech;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import thaumcraft.common.entities.monster.EntityPech;

/** Port of 1.12.2 AIPechTradePlayer: stands still while somebody trades with it. */
public class AIPechTradePlayer extends Goal {
    private final EntityPech pech;

    public AIPechTradePlayer(EntityPech pech) {
        this.pech = pech;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return this.pech.isAlive() && !this.pech.isInWater() && this.pech.isTamed() && this.pech.onGround() && !this.pech.hurtMarked && this.pech.trading;
    }

    @Override
    public void start() {
        this.pech.getNavigation().stop();
    }

    @Override
    public void stop() {
        this.pech.trading = false;
    }
}
