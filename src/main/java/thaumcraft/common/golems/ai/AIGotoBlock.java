package thaumcraft.common.golems.ai;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 AIGotoBlock. */
public class AIGotoBlock extends AIGoto {
    public AIGotoBlock(EntityThaumcraftGolem golem) {
        super(golem);
    }

    @Override
    protected List<Task> getTasks(ServerLevel level) {
        return TaskHandler.getBlockTasksSorted(level, this.golem.getUUID(), this.golem);
    }

    @Override
    protected void onTaskTaken(Task task) {
        this.targetBlock = this.getAdjacentSpace(task.getPos());
    }

    /** The nearest free place beside the block. */
    private @Nullable BlockPos getAdjacentSpace(BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream().map(pos::relative).filter(side -> !this.golem.level().getBlockState(side).blocksMotion())
                .min(Comparator.comparingDouble(side -> side.distToCenterSqr(this.golem.position()))).orElse(null);
    }

    private BlockPos target(Task task) {
        return this.targetBlock == null ? task.getPos() : this.targetBlock;
    }

    @Override
    protected double distanceTo(Task task) {
        return task.getType() == 1 ? this.golem.distanceToSqr(task.getEntity()) : this.target(task).distToCenterSqr(this.golem.position());
    }

    @Override
    protected void moveTo(Task task) {
        Vec3 way = this.target(task).getCenter();
        this.golem.getNavigation().moveTo(way.x, way.y, way.z, this.golem.getGolemMoveSpeed());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.golem.getTask() != null) {
            this.golem.getLookControl().setLookAt(this.golem.getTask().getPos().getCenter());
        }
    }

    @Override
    protected boolean canEasilyReach(Task task) {
        BlockPos pos = task.getPos();
        if (pos.distToCenterSqr(this.golem.position()) < this.minDist) {
            return true;
        }
        Path path = this.golem.getNavigation().createPath(pos, 0);
        Node end = path == null ? null : path.getEndNode();
        if (end == null) {
            return false;
        }
        BlockPos off = end.asBlockPos().subtract(pos);
        // the way to a block ends on top of it, and may end one above that
        int y = off.getX() == 0 && off.getZ() == 0 && off.getY() == 2 ? 1 : off.getY();
        return off.getX() * off.getX() + off.getZ() * off.getZ() + y * y < 2.25;
    }
}
