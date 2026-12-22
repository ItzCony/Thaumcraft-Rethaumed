package thaumcraft.common.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;

/** 1.12 ChunkEvents and ServerEvents.tickChunkRegeneration: chunks from before the mod get what the config asks for. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ChunkRegeneration {
    private static final int CHUNKS_PER_TICK = 10;
    // TODO(structures): regenStructure, for the mounds and the cultist portals
    private static final Map<String, BooleanValue> REGEN = Map.of(
            "ore_cinnabar", ModConfig.REGEN_CINNABAR, "ore_amber", ModConfig.REGEN_AMBER, "ore_quartz", ModConfig.REGEN_QUARTZ,
            "crystals", ModConfig.REGEN_CRYSTALS, "crystals_nether", ModConfig.REGEN_CRYSTALS, "vegetation", ModConfig.REGEN_TREES);
    private static final Map<ResourceKey<Level>, Queue<ChunkPos>> QUEUE = new HashMap<>();

    @SubscribeEvent
    static void load(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        String key = ModConfig.REGEN_KEY.get();
        Set<String> done = chunk.getExistingData(ModAttachments.REGENERATED.get()).orElse(Set.of());
        if (done.contains(key)) return;
        if (!event.isNewChunk() && REGEN.values().stream().anyMatch(BooleanValue::get)) {
            Thaumcraft.LOGGER.warn("World gen was never run for chunk at {}. Adding to queue for regeneration.", chunk.getPos());
            QUEUE.computeIfAbsent(level.dimension(), _ -> new ArrayDeque<>()).add(chunk.getPos());
        }
        done = new HashSet<>(done);
        done.add(key);
        chunk.setData(ModAttachments.REGENERATED.get(), Set.copyOf(done));
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Queue<ChunkPos> chunks = QUEUE.get(level.dimension());
        if (chunks == null || chunks.isEmpty()) return;
        int count = 0;
        for (ChunkPos pos; count < CHUNKS_PER_TICK && (pos = chunks.poll()) != null; count++) {
            regenerate(level, pos);
        }
        Thaumcraft.LOGGER.info("[Thaumcraft] Regenerated {} chunks. {} chunks left", count, chunks.size());
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        QUEUE.clear();
    }

    /** Runs the features of this mod that the config wants again. */
    public static void regenerate(ServerLevel level, ChunkPos pos) {
        RandomSource random = RandomSource.create(level.getSeed());
        long xSeed = random.nextLong() >> 3;
        long zSeed = random.nextLong() >> 3;
        random.setSeed(xSeed * pos.x() + zSeed * pos.z() ^ level.getSeed());
        BlockPos origin = new BlockPos(pos.getMinBlockX(), level.getMinY(), pos.getMinBlockZ());
        for (HolderSet<PlacedFeature> step : level.getBiome(origin.offset(8, 50 - level.getMinY(), 8)).value().getGenerationSettings().features()) {
            for (Holder<PlacedFeature> feature : step) {
                boolean wanted = feature.unwrapKey().map(ResourceKey::identifier)
                        .filter(id -> id.getNamespace().equals(Thaumcraft.MODID) && REGEN.containsKey(id.getPath()))
                        .map(id -> REGEN.get(id.getPath()).get()).orElse(false);
                if (wanted) feature.value().placeWithBiomeCheck(level, level.getChunkSource().getGenerator(), random, origin);
            }
        }
    }

    private ChunkRegeneration() {}
}
