package thaumcraft.common.lib.events;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import thaumcraft.Thaumcraft;

/**
 * Port of 1.12 {@code ServerEvents.addRunnableServer}: run something on the server thread after a number of ticks of
 * a given level (counted at the end of that level's tick, as in 1.12). Pending tasks are dropped when the server stops.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ServerTasks {
    private static final class Task {
        final ResourceKey<Level> dimension;
        final Runnable runnable;
        int delay;

        Task(ResourceKey<Level> dimension, Runnable runnable, int delay) {
            this.dimension = dimension;
            this.runnable = runnable;
            this.delay = delay;
        }
    }

    /** Only touched on the server thread. */
    private static final List<Task> TASKS = new ArrayList<>();

    private ServerTasks() {}

    public static void schedule(ServerLevel level, int delay, Runnable runnable) {
        TASKS.add(new Task(level.dimension(), runnable, delay));
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || TASKS.isEmpty()) {
            return;
        }
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task task = it.next();
            if (task.dimension == level.dimension() && task.delay-- <= 0) {
                it.remove();
                due.add(task);
            }
        }
        // run after the scan: a task may schedule further tasks
        for (Task task : due) {
            try {
                task.runnable.run();
            } catch (RuntimeException e) {
                Thaumcraft.LOGGER.error("Delayed server task failed", e);
            }
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        TASKS.clear();
    }
}
