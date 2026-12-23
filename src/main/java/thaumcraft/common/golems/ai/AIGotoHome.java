package thaumcraft.common.golems.ai;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.golems.EntityThaumcraftGolem;

/** Port of 1.12.2 AIGotoHome: back to where it was placed. TODO(seals): not while it has a task. */
public class AIGotoHome extends Goal {
    /** 1.12 counted to 50 and asked every third tick, now it is every other. */
    private static final int IDLE = 75;

    private final EntityThaumcraftGolem golem;
    private @Nullable Vec3 way;
    private int idleCounter = 15;

    public AIGotoHome(EntityThaumcraftGolem golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    private double distanceToHome() {
        return this.golem.getHomePosition().distToCenterSqr(this.golem.position());
    }

    @Override
    public boolean canUse() {
        if (this.idleCounter > 0) {
            this.idleCounter--;
            return false;
        }
        this.idleCounter = IDLE;
        double distance = this.distanceToHome();
        if (distance < 5.0) {
            return false;
        }
        BlockPos home = this.golem.getHomePosition();
        this.way = new Vec3(home.getX(), home.getY(), home.getZ());
        if (distance > 1024.0) {
            this.way = DefaultRandomPos.getPosTowards(this.golem, 16, 7, this.way, Mth.HALF_PI);
        }
        return this.way != null;
    }

    @Override
    public void start() {
        this.golem.getNavigation().moveTo(this.way.x, this.way.y, this.way.z, this.golem.getGolemMoveSpeed());
    }

    @Override
    public boolean canContinueToUse() {
        return !this.golem.getNavigation().isDone() && this.distanceToHome() > 3.0;
    }

    @Override
    public void stop() {
        this.idleCounter = IDLE;
        this.golem.getNavigation().stop();
    }
}
