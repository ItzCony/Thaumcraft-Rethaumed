package thaumcraft.common.lib.events;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.common.lib.network.fx.EssentiaSourcePayload;

/**
 * Port of 1.12.2 EssentiaHandler: devices that draw essentia through the air. The sources around a device are remembered, the
 * nearest first; when none of them has what it wants, they are looked for again, but not sooner than 10 s later.
 * TODO(mirrors): essentia mirrors as sources, and as devices.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class EssentiaHandler {
    private static final long DELAY = 10000L;
    private static final Map<GlobalPos, List<BlockPos>> SOURCES = new HashMap<>();
    /** When to look again, in ms. */
    private static final Map<GlobalPos, Long> SOURCES_DELAY = new HashMap<>();

    private EssentiaHandler() {}

    /**
     * Takes one point of essentia from the nearest source that has it.
     *
     * @param direction look only this way, or all around
     * @param extend    ticks by which the visible stream lasts longer
     */
    public static boolean drainEssentia(BlockEntity tile, Aspect aspect, @Nullable Direction direction, int range, int extend) {
        if (!(tile.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        GlobalPos key = GlobalPos.of(level.dimension(), tile.getBlockPos());
        List<BlockPos> sources = SOURCES.get(key);
        if (sources == null) {
            sources = findSources(level, key, direction, range);
            if (sources.isEmpty()) {
                return false;
            }
            SOURCES.put(key, sources);
        }
        for (BlockPos pos : sources) {
            if (!(level.getBlockEntity(pos) instanceof IAspectSource source)) {
                break;
            }
            if (!source.isBlocked() && source.takeFromContainer(aspect, 1)) {
                BlockPos to = tile.getBlockPos();
                PacketDistributor.sendToPlayersNear(level, null, to.getX(), to.getY(), to.getZ(), 32.0,
                        new EssentiaSourcePayload(to, pos, aspect.getColor(), extend));
                return true;
            }
        }
        SOURCES.remove(key);
        SOURCES_DELAY.put(key, System.currentTimeMillis() + DELAY);
        return false;
    }

    private static List<BlockPos> findSources(ServerLevel level, GlobalPos key, @Nullable Direction direction, int range) {
        Long delay = SOURCES_DELAY.get(key);
        if (delay != null && delay > System.currentTimeMillis()) {
            return List.of();
        }
        SOURCES_DELAY.remove(key);
        Direction way = direction == null ? Direction.UP : direction;
        List<BlockPos> found = new ArrayList<>();
        for (int a = -range; a <= range; a++) {
            for (int b = -range; b <= range; b++) {
                // the far end is left out, as in 1.12
                for (int c = direction == null ? -range : 0; c < range; c++) {
                    BlockPos pos = switch (way.getAxis()) {
                        case Y -> key.pos().offset(a, c * way.getStepY(), b);
                        case Z -> key.pos().offset(a, b, c * way.getStepZ());
                        case X -> key.pos().offset(c * way.getStepX(), a, b);
                    };
                    if (!pos.equals(key.pos()) && level.getBlockEntity(pos) instanceof IAspectSource) {
                        found.add(pos);
                    }
                }
            }
        }
        if (found.isEmpty()) {
            SOURCES_DELAY.put(key, System.currentTimeMillis() + DELAY);
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(key.pos())));
        return found;
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        SOURCES.clear();
        SOURCES_DELAY.clear();
    }
}
