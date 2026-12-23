package thaumcraft.common.world.biomes;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModConfig;

/**
 * Where the magical forests are. In 1.12 each piece of land drew its biome from the list of its climate, and the forest was on
 * two of these lists. Climate now leads to one biome only, so a piece of land draws whether it is a magical forest in its place.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class MagicalForests {
    /** What a mixin makes of the biome source of the overworld. */
    public interface Source {
        void thaumcraft$setMagicalForests(MagicalForests forests);
    }

    /** The biomes of these two lists. */
    private static final TagKey<Biome> REPLACED =
            TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest_replaces"));
    /** A piece of land is 256 blocks wide; biomes are stored for four at once. */
    private static final int PIECE = 64;
    /** The weight of all others on the list for warm land and on the one for cool land. */
    private static final int WARM = 60;
    private static final int COOL = 40;
    private static final float COOL_TEMPERATURE = 0.3F;

    public final Holder<Biome> biome;
    private final long seed;
    private final int weight;
    private final SimplexNoise border;

    public MagicalForests(Holder<Biome> biome, long seed, int weight) {
        this.biome = biome;
        this.seed = RandomSupport.mixStafford13(seed ^ Thaumcraft.MODID.hashCode());
        this.weight = weight;
        this.border = new SimplexNoise(RandomSource.create(this.seed));
    }

    @SubscribeEvent
    static void onServerAboutToStart(ServerAboutToStartEvent event) {
        RegistryAccess registries = event.getServer().registryAccess();
        LevelStem overworld = registries.lookupOrThrow(Registries.LEVEL_STEM).getValue(LevelStem.OVERWORLD);
        if (ModConfig.GENERATE_MAGIC_FOREST.get() && overworld != null && overworld.generator().getBiomeSource() instanceof Source source) {
            source.thaumcraft$setMagicalForests(new MagicalForests(registries.lookupOrThrow(Registries.BIOME).getOrThrow(BiomeHandler.MAGICAL_FOREST),
                    event.getServer().getWorldGenSettings().options().seed(), ModConfig.MAGICAL_FOREST_WEIGHT.get()));
            overworld.generator().refreshFeaturesPerStep();
        }
    }

    /** @param found what grows there by the climate */
    public Holder<Biome> at(Holder<Biome> found, int quartX, int quartZ) {
        return this.weight > 0 && found.is(REPLACED)
                && this.isForest(quartX, quartZ, found.value().getBaseTemperature() < COOL_TEMPERATURE ? COOL : WARM) ? this.biome : found;
    }

    private boolean isForest(int quartX, int quartZ, int others) {
        double x = quartX + this.wave(quartX, quartZ);
        double z = quartZ + this.wave(quartZ + 5000, quartX);
        int pieceX = Mth.floor(x / PIECE);
        int pieceZ = Mth.floor(z / PIECE);
        double nearest = Double.MAX_VALUE;
        float roll = 0.0F;
        for (int i = pieceX - 1; i <= pieceX + 1; i++) {
            for (int j = pieceZ - 1; j <= pieceZ + 1; j++) {
                long random = RandomSupport.mixStafford13(this.seed ^ (i * 341873128712L + j * 132897987541L));
                double distance = Mth.square(middle(i, random) - x) + Mth.square(middle(j, random >> 16) - z);
                if (distance < nearest) {
                    nearest = distance;
                    roll = (random >>> 40) / (float) (1 << 24);
                }
            }
        }
        return roll * (this.weight + others) < this.weight;
    }

    private static double middle(int piece, long random) {
        return (piece + 0.15 + 0.7 * (random & 0xFFFF) / 0x10000) * PIECE;
    }

    /** Borders are not straight. */
    private double wave(int x, int z) {
        return this.border.getValue(x / 30.0, z / 30.0) * 9.0 + this.border.getValue(x / 8.0, z / 8.0) * 2.5;
    }
}
