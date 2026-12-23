package thaumcraft.common.golems.tasks;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.seals.SealHandler;

/** Port of 1.12.2 TaskHandler: what there is to do for golems. Nothing of it is saved. Only touched on the server thread. */
public final class TaskHandler {
    private static final int TASK_LIMIT = 10000;
    private static final Map<Level, Map<Integer, Task>> TASKS = new WeakHashMap<>();

    /** Tasks may come and go while someone walks through them. */
    public static Map<Integer, Task> getTasks(ServerLevel level) {
        return TASKS.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
    }

    public static void addTask(ServerLevel level, Task task) {
        Map<Integer, Task> tasks = getTasks(level);
        if (tasks.size() > TASK_LIMIT) {
            Iterator<Task> it = tasks.values().iterator();
            it.next();
            it.remove();
        }
        tasks.put(task.getId(), task);
    }

    public static @Nullable Task getTask(ServerLevel level, int id) {
        return getTasks(level).get(id);
    }

    /** What nobody has taken yet, the nearest first; a step of priority is worth 256 of the squared distance. */
    private static List<Task> getTasksSorted(ServerLevel level, int type, @Nullable UUID uuid, EntityThaumcraftGolem golem) {
        return getTasks(level).values().stream()
                .filter(task -> !task.isReserved() && task.getType() == type
                        && (uuid == null || task.getGolemUUID() == null || uuid.equals(task.getGolemUUID())))
                .filter(task -> {
                    if (type == 1 && task.getEntity().isRemoved()) {
                        task.setSuspended(true);
                        return false;
                    }
                    return true;
                })
                .sorted(Comparator.comparingDouble(task -> task.getPos().distToCenterSqr(golem.position()) - task.getPriority() * 256)).toList();
    }

    public static List<Task> getBlockTasksSorted(ServerLevel level, @Nullable UUID uuid, EntityThaumcraftGolem golem) {
        return getTasksSorted(level, 0, uuid, golem);
    }

    public static List<Task> getEntityTasksSorted(ServerLevel level, @Nullable UUID uuid, EntityThaumcraftGolem golem) {
        return getTasksSorted(level, 1, uuid, golem);
    }

    /** The golem has got there. */
    public static void completeTask(ServerLevel level, Task task, EntityThaumcraftGolem golem) {
        if (!task.isCompleted() && !task.isSuspended()) {
            ISealEntity seal = SealHandler.getSealEntity(level, task.getSealPos());
            task.setCompletion(seal == null || seal.getSeal().onTaskCompletion(level, golem, task));
        }
    }

    /** Once a second. */
    public static void clearSuspendedOrExpiredTasks(ServerLevel level) {
        for (Iterator<Task> it = getTasks(level).values().iterator(); it.hasNext(); ) {
            Task task = it.next();
            if (!task.isSuspended() && task.getLifespan() > 0) {
                task.setLifespan((short) (task.getLifespan() - 1));
                continue;
            }
            ISealEntity seal = SealHandler.getSealEntity(level, task.getSealPos());
            if (seal != null) {
                seal.getSeal().onTaskSuspension(level, task);
            }
            it.remove();
        }
    }

    public static void onLevelUnload(ServerLevel level) {
        TASKS.remove(level);
    }

    private TaskHandler() {}
}
