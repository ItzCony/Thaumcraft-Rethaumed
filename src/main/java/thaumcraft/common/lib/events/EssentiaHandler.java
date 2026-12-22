package thaumcraft.common.lib.events;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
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
import thaumcraft.common.tiles.devices.TileMirrorEssentia;

/**
 * Port of 1.12.2 EssentiaHandler: devices that draw essentia through the air. The sources around a device are remembered, the
 * nearest first; when none of them has what it wants, they are looked for again, but not sooner than 10 s later.
 * Essentia mirrors pass on what is around the mirror they are linked to.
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
        return drainEssentia(tile, aspect, direction, range, false, extend, () -> true);
    }

    /**
     * @param ignoreMirrors leave essentia mirrors out, so that mirrors never look through each other
     * @param confirm       asked once a source is found; the essentia stays there unless it returns true
     */
    public static boolean drainEssentia(BlockEntity tile, Aspect aspect, @Nullable Direction direction, int range, boolean ignoreMirrors,
            int extend, BooleanSupplier confirm) {
        if (!(tile.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        for (BlockPos pos : getSources(level, tile, direction, range)) {
            if (!(level.getBlockEntity(pos) instanceof IAspectSource source)) {
                break;
            }
            if (isUsable(source, ignoreMirrors) && source.doesContainerContainAmount(aspect, 1)) {
                if (!confirm.getAsBoolean() || !source.takeFromContainer(aspect, 1)) {
                    return false;
                }
                stream(level, tile, tile.getBlockPos(), pos, aspect, extend);
                return true;
            }
        }
        forget(level, tile);
        return false;
    }

    /** Puts one point of essentia into the nearest container that takes it, into an empty one only if there is no other. */
    public static boolean addEssentia(BlockEntity tile, Aspect aspect, @Nullable Direction direction, int range, boolean ignoreMirrors, int extend) {
        if (!(tile.getLevel() instanceof ServerLevel level)) {
            return false;
        }
        List<BlockPos> sources = getSources(level, tile, direction, range);
        for (boolean empty : new boolean[] {false, true}) {
            for (BlockPos pos : sources) {
                if (!(level.getBlockEntity(pos) instanceof IAspectSource source)) {
                    break;
                }
                if (isUsable(source, ignoreMirrors) && source.doesContainerAccept(aspect) && source.getAspects().visSize() == 0 == empty
                        && source.addToContainer(aspect, 1) <= 0) {
                    stream(level, tile, pos, tile.getBlockPos(), aspect, extend);
                    return true;
                }
            }
        }
        forget(level, tile);
        return false;
    }

    /** Whether {@link #drainEssentia} would find the aspect. */
    public static boolean findEssentia(BlockEntity tile, Aspect aspect, @Nullable Direction direction, int range, boolean ignoreMirrors) {
        return anySource(tile, direction, range, ignoreMirrors, source -> source.doesContainerContainAmount(aspect, 1));
    }

    /** Whether {@link #addEssentia} would find a place for the aspect. */
    public static boolean canAcceptEssentia(BlockEntity tile, Aspect aspect, @Nullable Direction direction, int range, boolean ignoreMirrors) {
        return anySource(tile, direction, range, ignoreMirrors, source -> source.doesContainerAccept(aspect));
    }

    private static boolean anySource(BlockEntity tile, @Nullable Direction direction, int range, boolean ignoreMirrors, Predicate<IAspectSource> test) {
        if (tile.getLevel() instanceof ServerLevel level) {
            for (BlockPos pos : getSources(level, tile, direction, range)) {
                if (!(level.getBlockEntity(pos) instanceof IAspectSource source)) {
                    break;
                }
                if (isUsable(source, ignoreMirrors) && test.test(source)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isUsable(IAspectSource source, boolean ignoreMirrors) {
        return !source.isBlocked() && !(ignoreMirrors && source instanceof TileMirrorEssentia);
    }

    private static void stream(ServerLevel level, BlockEntity tile, BlockPos to, BlockPos from, Aspect aspect, int extend) {
        BlockPos pos = tile.getBlockPos();
        PacketDistributor.sendToPlayersNear(level, null, pos.getX(), pos.getY(), pos.getZ(), 32.0,
                new EssentiaSourcePayload(to, from, aspect.getColor(), extend));
    }

    private static List<BlockPos> getSources(ServerLevel level, BlockEntity tile, @Nullable Direction direction, int range) {
        GlobalPos key = GlobalPos.of(level.dimension(), tile.getBlockPos());
        List<BlockPos> sources = SOURCES.get(key);
        if (sources == null) {
            sources = findSources(level, key, direction, range);
            if (!sources.isEmpty()) {
                SOURCES.put(key, sources);
            }
        }
        return sources;
    }

    /** None of the sources would do: look for others after a while. */
    private static void forget(ServerLevel level, BlockEntity tile) {
        GlobalPos key = GlobalPos.of(level.dimension(), tile.getBlockPos());
        if (SOURCES.remove(key) != null) {
            SOURCES_DELAY.put(key, System.currentTimeMillis() + DELAY);
        }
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
                    if (!pos.equals(key.pos()) && level.getBlockEntity(pos) instanceof IAspectSource source
                            // a mirror does not feed the one it is linked to
                            && !(source instanceof TileMirrorEssentia mirror && key.equals(mirror.link)
                                    && level.getBlockEntity(key.pos()) instanceof TileMirrorEssentia)) {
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
