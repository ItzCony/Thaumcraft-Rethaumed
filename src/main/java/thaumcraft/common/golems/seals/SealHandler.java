package thaumcraft.common.golems.seals;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.network.SealPayload;
import thaumcraft.init.ModAttachments;

/** Port of 1.12.2 SealHandler: the kinds of seals and all that are placed. They are saved with the chunk of their block. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class SealHandler {
    private static final Map<String, Supplier<? extends ISeal>> TYPES = new LinkedHashMap<>();
    /** Of the server and of the client, each on its own thread. */
    private static final Map<Level, Map<SealPos, SealEntity>> SEALS = Collections.synchronizedMap(new WeakHashMap<>());

    static {
        List.<Supplier<? extends ISeal>>of(SealPickup::new, SealPickupAdvanced::new, SealFill::new, SealFillAdvanced::new, SealEmpty::new,
                SealEmptyAdvanced::new, SealHarvest::new, SealButcher::new, SealGuard::new, SealGuardAdvanced::new, SealLumber::new,
                SealBreaker::new, SealUse::new, SealProvide::new, SealStock::new, SealBreakerAdvanced::new).forEach(SealHandler::registerSeal);
    }

    public static void registerSeal(Supplier<? extends ISeal> seal) {
        TYPES.putIfAbsent(seal.get().getKey(), seal);
    }

    public static Set<String> getRegisteredSeals() {
        return Collections.unmodifiableSet(TYPES.keySet());
    }

    public static @Nullable ISeal createSeal(String key) {
        Supplier<? extends ISeal> type = TYPES.get(key);
        return type == null ? null : type.get();
    }

    private static Map<SealPos, SealEntity> seals(Level level) {
        return SEALS.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
    }

    public static Collection<SealEntity> getSeals(Level level) {
        return seals(level).values();
    }

    public static List<SealEntity> getSealsInRange(Level level, BlockPos source, int range) {
        return getSeals(level).stream().filter(seal -> seal.getSealPos().pos().distSqr(source) <= range * range).toList();
    }

    public static @Nullable SealEntity getSealEntity(Level level, @Nullable SealPos pos) {
        return pos == null ? null : seals(level).get(pos);
    }

    /** @return false when there is a seal already */
    public static boolean addSealEntity(ServerLevel level, BlockPos pos, Direction face, ISeal seal, Player player) {
        SealEntity entity = new SealEntity(new SealPos(pos, face), seal);
        entity.setOwner(player.getStringUUID());
        if (seals(level).putIfAbsent(entity.getSealPos(), entity) != null) {
            return false;
        }
        level.getChunkAt(pos).getData(ModAttachments.SEALS).add(entity);
        changed(level, entity);
        return true;
    }

    /** Its settings are to be saved and everyone hears of them. */
    public static void changed(ServerLevel level, SealEntity seal) {
        level.getChunkAt(seal.getSealPos().pos()).markUnsaved();
        seal.syncToClient(level);
    }

    /** @param quiet without giving its item back */
    public static void removeSealEntity(ServerLevel level, SealPos pos, boolean quiet) {
        SealEntity entity = seals(level).get(pos);
        if (entity == null) {
            return;
        }
        LevelChunk chunk = level.getChunkAt(pos.pos());
        chunk.getData(ModAttachments.SEALS).remove(entity);
        chunk.markUnsaved();
        if (!quiet) {
            level.addFreshEntity(new ItemEntity(level, pos.pos().getX() + 0.5 + pos.face().getStepX() / 1.7F,
                    pos.pos().getY() + 0.5 + pos.face().getStepY() / 1.7F, pos.pos().getZ() + 0.5 + pos.face().getStepZ() / 1.7F,
                    ItemSealPlacer.getSealStack(entity.getSeal().getKey())));
        }
        drop(level, entity);
    }

    /** Out of the world, by hand or with its chunk. */
    private static void drop(ServerLevel level, SealEntity entity) {
        SealPos pos = entity.getSealPos();
        seals(level).remove(pos);
        entity.getSeal().onRemoval(level, pos.pos(), pos.face());
        SealEntity.suspendTasks(level, pos);
        PacketDistributor.sendToPlayersInDimension(level, new SealPayload(pos, Optional.empty()));
    }

    /** Client: a seal has come, gone or changed. An open window goes on with the same object. */
    public static @Nullable SealEntity receive(Level level, SealPayload payload) {
        if (payload.data().isEmpty()) {
            seals(level).remove(payload.pos());
            return null;
        }
        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), payload.data().get());
        SealEntity known = seals(level).get(payload.pos());
        if (known != null && known.getSeal().getKey().equals(input.getStringOr("type", ""))) {
            known.read(input);
            return known;
        }
        SealEntity seal = SealEntity.create(input);
        if (seal != null) {
            seals(level).put(payload.pos(), seal);
        }
        return seal;
    }

    private static void tickSealEntities(ServerLevel level) {
        // sic: 1.12 counted for all dimensions together, so that some of them never looked whether a seal still has its block
        boolean check = level.getGameTime() % 20 == 0;
        for (SealEntity seal : getSeals(level)) {
            SealPos pos = seal.getSealPos();
            if (!level.isLoaded(pos.pos())) {
                continue;
            }
            try {
                if (check && !seal.getSeal().canPlaceAt(level, pos.pos(), pos.face())) {
                    removeSealEntity(level, pos, false);
                } else {
                    seal.tickSealEntity(level);
                }
            } catch (RuntimeException e) {
                Thaumcraft.LOGGER.error("Removing invalid seal at {}", pos, e);
                removeSealEntity(level, pos, false);
            }
        }
    }

    // ------------------------------------------------------------ events

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            if (level.getGameTime() % 20 == 0) {
                TaskHandler.clearSuspendedOrExpiredTasks(level);
            }
            tickSealEntities(level);
        }
    }

    @SubscribeEvent
    static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk && chunk.hasData(ModAttachments.SEALS)) {
            for (SealEntity seal : chunk.getData(ModAttachments.SEALS)) {
                seals(level).put(seal.getSealPos(), seal);
            }
        }
    }

    @SubscribeEvent
    static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk && chunk.hasData(ModAttachments.SEALS)) {
            chunk.getData(ModAttachments.SEALS).forEach(seal -> drop(level, seal));
        }
    }

    @SubscribeEvent
    static void onChunkSent(ChunkWatchEvent.Sent event) {
        ChunkPos pos = event.getPos();
        if (event.getLevel().getChunkSource().getChunkNow(pos.x(), pos.z()) instanceof LevelChunk chunk && chunk.hasData(ModAttachments.SEALS)) {
            for (SealEntity seal : chunk.getData(ModAttachments.SEALS)) {
                PacketDistributor.sendToPlayer(event.getPlayer(), seal.payload(event.getLevel().registryAccess()));
            }
        }
    }

    @SubscribeEvent
    static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            SEALS.remove(level);
            if (level instanceof ServerLevel server) {
                TaskHandler.onLevelUnload(server);
                GolemHelper.getProvisionRequests(server).clear();
            }
        }
    }

    private SealHandler() {}
}
