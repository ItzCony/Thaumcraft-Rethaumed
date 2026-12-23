package thaumcraft.common.golems.ai;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 AIGoto: takes the nearest task it can do, goes there and has the seal do it. */
public abstract class AIGoto extends Goal {
    /** 1.12 counted to 5 and asked every third tick, now it is every other. */
    private static final int COOLDOWN = 8;

    protected final EntityThaumcraftGolem golem;
    /** How close it has to get, squared. */
    protected double minDist = 4.0;
    protected @Nullable BlockPos targetBlock;
    private int taskCounter = -1;
    private int cooldown;
    private int pause;
    private @Nullable BlockPos prevRamble;

    protected AIGoto(EntityThaumcraftGolem golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    protected abstract List<Task> getTasks(ServerLevel level);

    protected abstract boolean canEasilyReach(Task task);

    protected abstract void onTaskTaken(Task task);

    protected abstract double distanceTo(Task task);

    protected abstract void moveTo(Task task);

    @Override
    public boolean canUse() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        this.cooldown = COOLDOWN;
        if (this.golem.getTask() != null && !this.golem.getTask().isSuspended() || !(this.golem.level() instanceof ServerLevel level)) {
            return false;
        }
        this.targetBlock = null;
        for (Task task : this.getTasks(level)) {
            ISealEntity seal = GolemHelper.getSealEntity(level, task.getSealPos());
            if (this.golem.isValidFor(seal) && task.canGolemPerformTask(this.golem) && this.golem.isWithinHome(task.getPos()) && this.canEasilyReach(task)) {
                this.onTaskTaken(task);
                this.golem.takeTask(task);
                if (seal != null) {
                    seal.getSeal().onTaskStarted(level, this.golem, task);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        this.moveTo(this.golem.getTask());
        this.taskCounter = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.taskCounter >= 0 && this.taskCounter <= 1000 && this.golem.getTask() != null && !this.golem.getTask().isSuspended();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Task task = this.golem.getTask();
        if (task == null || this.pause-- > 0) {
            return;
        }
        if (this.distanceTo(task) > this.minDist) {
            task.setCompletion(false);
            if (++this.taskCounter % 5 == 0) {
                BlockPos here = this.golem.blockPosition();
                if (here.equals(this.prevRamble)) {
                    // stuck, so it wanders about
                    Vec3 way = DefaultRandomPos.getPosTowards(this.golem, 6, 4, Vec3.atLowerCornerOf(task.getPos()), Mth.HALF_PI);
                    if (way != null) {
                        this.golem.getNavigation().moveTo(way.x + 0.5, way.y + 0.5, way.z + 0.5, this.golem.getGolemMoveSpeed());
                    }
                } else {
                    this.moveTo(task);
                }
                this.prevRamble = here;
            }
        } else {
            TaskHandler.completeTask((ServerLevel) this.golem.level(), task, this.golem);
            // the seal may have given it another one
            if (this.golem.getTask() != null && this.golem.getTask().isCompleted()) {
                this.taskCounter = Math.min(this.taskCounter, 0) - 1;
                this.pause = 0;
            } else {
                this.pause = 10;
            }
        }
    }

    @Override
    public void stop() {
        Task task = this.golem.getTask();
        if (task != null) {
            if (!task.isCompleted() && task.isReserved()) {
                this.golem.emote(EntityThaumcraftGolem.EMOTE_CONFUSED);
            }
            if (task.isCompleted() && !task.isSuspended()) {
                task.setSuspended(true);
            }
            task.setReserved(false);
        }
    }
}
