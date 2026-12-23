package thaumcraft.common.golems.ai;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 AIGotoEntity. */
public class AIGotoEntity extends AIGoto {
    public AIGotoEntity(EntityThaumcraftGolem golem) {
        super(golem);
    }

    @Override
    protected List<Task> getTasks(ServerLevel level) {
        return TaskHandler.getEntityTasksSorted(level, this.golem.getUUID(), this.golem);
    }

    @Override
    protected void onTaskTaken(Task task) {
        float half = task.getEntity().getBbWidth() / 2.0F;
        this.minDist = 3.5 + half * half;
    }

    @Override
    protected double distanceTo(Task task) {
        return task.getType() == 1 ? this.golem.distanceToSqr(task.getEntity()) : task.getPos().distToCenterSqr(this.golem.position());
    }

    @Override
    protected void moveTo(Task task) {
        if (task.getEntity() != null) {
            this.golem.getNavigation().moveTo(task.getEntity(), this.golem.getGolemMoveSpeed());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.golem.getTask() != null && this.golem.getTask().getEntity() != null) {
            this.golem.getLookControl().setLookAt(this.golem.getTask().getEntity(), 10.0F, this.golem.getMaxHeadXRot());
        }
    }

    @Override
    protected boolean canEasilyReach(Task task) {
        Entity entity = task.getEntity();
        if (this.golem.distanceToSqr(entity) < this.minDist) {
            return true;
        }
        Path path = this.golem.getNavigation().createPath(entity, 0);
        Node end = path == null ? null : path.getEndNode();
        if (end == null) {
            return false;
        }
        int x = end.x - entity.getBlockX();
        int z = end.z - entity.getBlockZ();
        return x * x + z * z < this.minDist;
    }
}
