package thaumcraft.common.golems.ai;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

/** Port of 1.12.2 PathNavigateGolemAir: takes a short cut whenever it sees one. */
public class PathNavigateGolemAir extends PathNavigation {
    public PathNavigateGolemAir(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new FlightNodeProcessor();
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected boolean canUpdatePath() {
        return true;
    }

    @Override
    public boolean canNavigateGround() {
        return false;
    }

    @Override
    protected Vec3 getTempMobPos() {
        return new Vec3(this.mob.getX(), this.mob.getY(0.5), this.mob.getZ());
    }

    @Override
    protected boolean canMoveDirectly(Vec3 start, Vec3 stop) {
        return isClearForMovementBetween(this.mob, start, stop, false);
    }

    @Override
    protected void followThePath() {
        Vec3 pos = this.getTempMobPos();
        if (pos.distanceToSqr(this.path.getEntityPosAtNode(this.mob, this.path.getNextNodeIndex())) < this.mob.getBbWidth() * this.mob.getBbWidth()) {
            this.path.advance();
        }
        for (int i = Math.min(this.path.getNextNodeIndex() + 6, this.path.getNodeCount() - 1); i > this.path.getNextNodeIndex(); i--) {
            Vec3 node = this.path.getEntityPosAtNode(this.mob, i);
            if (node.distanceToSqr(pos) <= 36.0 && this.canMoveDirectly(pos, node)) {
                this.path.setNextNodeIndex(i);
                break;
            }
        }
        this.doStuckDetection(pos);
    }
}
