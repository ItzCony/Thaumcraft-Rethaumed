package thaumcraft.common.lib.events;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.lib.utils.BlockUtils;

/** Port of the 1.12.2 ServerEvents.addBreaker queue: blocks that magic breaks over some ticks, at the cost of vis. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class BlockBreaker {
    private static final Map<ResourceKey<Level>, Queue<BreakData>> QUEUES = new HashMap<>();

    private record BreakData(BlockPos pos, BlockState source, ServerPlayer player, boolean fx, boolean silk, int fortune, float strength,
            float durability, float durabilityMax, float visCost) {
        private BreakData weaker() {
            return new BreakData(this.pos, this.source, this.player, this.fx, this.silk, this.fortune, this.strength,
                    this.durability - this.strength, this.durabilityMax, this.visCost);
        }
    }

    /**
     * @param fx       whether the cracks show
     * @param strength how much durability is lost each tick
     * @param delay    ticks before it starts
     * @param visCost  what the aura pays once it breaks; without it nothing happens
     */
    public static void add(ServerLevel level, BlockPos pos, BlockState source, ServerPlayer player, boolean fx, boolean silk, int fortune,
            float strength, float durability, int delay, float visCost) {
        BreakData data = new BreakData(pos.immutable(), source, player, fx, silk, fortune, strength, durability, durability, visCost);
        if (delay > 0) {
            ServerTasks.schedule(level, delay, () -> queue(level).add(data));
        } else {
            queue(level).add(data);
        }
    }

    private static Queue<BreakData> queue(ServerLevel level) {
        return QUEUES.computeIfAbsent(level.dimension(), dimension -> new ArrayDeque<>());
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            tick(level);
        }
    }

    /** 1.12 tickBlockBreak. */
    public static void tick(ServerLevel level) {
        Queue<BreakData> queue = queue(level);
        for (int i = queue.size(); i > 0; i--) {
            BreakData data = queue.remove();
            if (!BlockUtils.isUnchanged(level, data.pos(), data.source())) {
                if (data.fx()) {
                    progress(level, data, -1);
                }
            } else if ((data.visCost() <= 0.0F || AuraHelper.getVis(level, data.pos()) >= data.visCost())
                    && level.mayInteract(data.player(), data.pos()) && data.source().getDestroySpeed(level, data.pos()) >= 0.0F) {
                if (data.fx()) {
                    progress(level, data, (int) ((1.0F - data.durability() / data.durabilityMax()) * 10.0F));
                }
                BreakData left = data.weaker();
                if (left.durability() > 0.0F) {
                    queue.add(left);
                    continue;
                }
                BlockUtils.harvestBlock(data.player(), data.pos(), true, data.silk(), data.fortune(), false);
                if (data.fx()) {
                    progress(level, data, -1);
                }
                if (data.visCost() > 0.0F) {
                    AuraHelper.drainVis(level, data.pos(), data.visCost(), false);
                }
            } else if (data.fx()) {
                progress(level, data, -1); // 1.12 left the cracks there
            }
        }
    }

    private static void progress(ServerLevel level, BreakData data, int progress) {
        level.destroyBlockProgress(data.pos().hashCode(), data.pos(), progress);
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        QUEUES.clear();
    }

    private BlockBreaker() {}
}
