package thaumcraft.common.world.aura;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;

/**
 * Port of 1.12.2 AuraHandler. Keeps an index of the aura of every loaded chunk per dimension
 * (1.12 AuraWorld); the data itself lives in the chunk attachment {@link ModAttachments#AURA}.
 * Server side only: on the client every query returns 0.
 */
public final class AuraHandler {
    public static final int AURA_CEILING = 500;

    private static final Map<ResourceKey<Level>, Map<Long, AuraChunk>> AURAS = new ConcurrentHashMap<>();

    // ---- loaded-chunk index (1.12 addAuraChunk / removeAuraChunk / removeAuraWorld) ----

    static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        AuraChunk ac;
        if (chunk.hasData(ModAttachments.AURA.get())) {
            ac = chunk.getData(ModAttachments.AURA.get());
        } else {
            ac = generateAura(level, chunk, level.getRandom());
            chunk.setData(ModAttachments.AURA.get(), ac);
        }
        ac.loc = chunk.getPos();
        ac.owner = chunk;
        AURAS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>()).put(chunk.getPos().pack(), ac);
    }

    static void onChunkUnload(ServerLevel level, LevelChunk chunk) {
        Map<Long, AuraChunk> world = AURAS.get(level.dimension());
        if (world == null) return;
        AuraChunk ac = world.remove(chunk.getPos().pack());
        if (ac != null) ac.owner = null;
    }

    static void onLevelUnload(ServerLevel level) {
        AURAS.remove(level.dimension());
        TaintHelper.onLevelUnload(level);
    }

    static @Nullable Map<Long, AuraChunk> getAuraWorld(ServerLevel level) {
        return AURAS.get(level.dimension());
    }

    public static @Nullable AuraChunk getAuraChunk(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) return null;
        Map<Long, AuraChunk> world = AURAS.get(level.dimension());
        return world == null ? null : world.get(ChunkPos.pack(pos));
    }

    // ---- generation ----

    /**
     * 1.12 generateAura: base = average biome modifier of this chunk and its 4 neighbours * 500, +-10 % noise.
     * 1.12 biomes were 2D and sampled at y=50; with 3D biomes that often hits a cave biome, so the surface
     * height of the chunk centre is used instead.
     * Blacklisted biomes get none.
     */
    static AuraChunk generateAura(ServerLevel level, LevelChunk chunk, RandomSource rand) {
        ChunkPos cp = chunk.getPos();
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8);
        if (!ModConfig.GENERATE_AURA.get() || BiomeHandler.isBlacklisted(level, new BlockPos(cp.x() * 16 + 8, y, cp.z() * 16 + 8))) {
            return new AuraChunk((short) 0, 0.0F, 0.0F);
        }
        float life = BiomeHandler.getBiomeAuraModifier(level.getBiome(new BlockPos(cp.x() * 16 + 8, y, cp.z() * 16 + 8)));
        for (int a = 0; a < 4; a++) {
            Direction dir = Direction.from2DDataValue(a);
            life += BiomeHandler.getBiomeAuraModifier(level.getBiome(new BlockPos(
                    (cp.x() + dir.getStepX()) * 16 + 8, y, (cp.z() + dir.getStepZ()) * 16 + 8)));
        }
        life /= 5.0F;
        float noise = (float) (1.0 + rand.nextGaussian() * 0.1F);
        short base = (short) (life * AURA_CEILING * noise);
        base = (short) Mth.clamp(base, 0, AURA_CEILING);
        return new AuraChunk(base, base, 0.0F);
    }

    // ---- queries / changes (1.12 AuraHandler statics behind AuraHelper) ----

    public static int getAuraBase(Level level, BlockPos pos) {
        AuraChunk ac = getAuraChunk(level, pos);
        return ac != null ? ac.getBase() : 0;
    }

    public static boolean shouldPreserveAura(Level level, @Nullable Player player, BlockPos pos) {
        return (player == null || ThaumcraftCapabilities.isResearchComplete(player, "AURAPRESERVE"))
                && getVis(level, pos) / getAuraBase(level, pos) < 0.1;
    }

    public static float getVis(Level level, BlockPos pos) {
        AuraChunk ac = getAuraChunk(level, pos);
        return ac != null ? ac.getVis() : 0.0F;
    }

    public static float getFlux(Level level, BlockPos pos) {
        AuraChunk ac = getAuraChunk(level, pos);
        return ac != null ? ac.getFlux() : 0.0F;
    }

    public static float getTotalAura(Level level, BlockPos pos) {
        AuraChunk ac = getAuraChunk(level, pos);
        return ac != null ? ac.getVis() + ac.getFlux() : 0.0F;
    }

    /** Flux relative to the chunk's base aura (1.12: flux / base, no guard against base 0). */
    public static float getFluxSaturation(Level level, BlockPos pos) {
        AuraChunk ac = getAuraChunk(level, pos);
        return ac != null ? ac.getFlux() / ac.getBase() : 0.0F;
    }

    public static void addVis(Level level, BlockPos pos, float amount) {
        if (amount < 0.0F) return;
        AuraChunk ac = getAuraChunk(level, pos);
        if (ac != null) ac.setVis(ac.getVis() + amount);
    }

    public static void addFlux(Level level, BlockPos pos, float amount) {
        if (amount < 0.0F) return;
        AuraChunk ac = getAuraChunk(level, pos);
        if (ac != null) ac.setFlux(ac.getFlux() + amount);
    }

    /** Takes up to {@code amount} vis from the chunk; returns how much was (or would be, if simulating) taken. */
    public static float drainVis(Level level, BlockPos pos, float amount, boolean simulate) {
        AuraChunk ac = getAuraChunk(level, pos);
        if (ac == null) return 0.0F;
        amount = Math.min(amount, ac.getVis());
        if (!simulate) ac.setVis(ac.getVis() - amount);
        return amount;
    }

    public static float drainFlux(Level level, BlockPos pos, float amount, boolean simulate) {
        AuraChunk ac = getAuraChunk(level, pos);
        if (ac == null) return 0.0F;
        amount = Math.min(amount, ac.getFlux());
        if (!simulate) ac.setFlux(ac.getFlux() - amount);
        return amount;
    }

    private AuraHandler() {}
}
