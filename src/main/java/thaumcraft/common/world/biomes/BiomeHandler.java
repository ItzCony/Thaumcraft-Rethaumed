package thaumcraft.common.world.biomes;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModConfig;

/**
 * Port of 1.12.2 BiomeHandler. Forge BiomeDictionary types are replaced by the matching
 * NeoForge common biome tags (c:is_hot, c:is_magical, ...).
 */
public final class BiomeHandler {
    public record BiomeInfo(float auraLevel, Aspect tag, boolean greatwood, float greatwoodChance) {}

    public static final ResourceKey<Biome> MAGICAL_FOREST = ResourceKey.create(Registries.BIOME, id("magical_forest"));
    /** This one and the next exist, but no world has them by itself, as in 1.12. */
    public static final ResourceKey<Biome> EERIE = ResourceKey.create(Registries.BIOME, id("eerie"));
    public static final ResourceKey<Biome> ELDRITCH = ResourceKey.create(Registries.BIOME, id("eldritch"));

    private static final TagKey<Biome> BLACKLIST = TagKey.create(Registries.BIOME, id("blacklist"));
    private static final TagKey<Biome> ORE_BLACKLIST = TagKey.create(Registries.BIOME, id("ore_blacklist"));
    private static final TagKey<DimensionType> DIMENSION_BLACKLIST = TagKey.create(Registries.DIMENSION_TYPE, id("blacklist"));
    private static final TagKey<DimensionType> DIMENSION_ORE_BLACKLIST = TagKey.create(Registries.DIMENSION_TYPE, id("ore_blacklist"));
    private static final Map<TagKey<Biome>, BiomeInfo> BIOME_INFO = new LinkedHashMap<>();

    static {
        // Same table and order as 1.12 registerBiomes(). DRY is registered twice there; the later
        // entry (0.125 / ENTROPY) overwrote the first one, so that is what is kept here.
        reg(Tags.Biomes.IS_AQUATIC, 0.33F, Aspect.WATER, false, 0.0F);            // WATER
        reg(Tags.Biomes.IS_OCEAN, 0.33F, Aspect.WATER, false, 0.0F);
        reg(Tags.Biomes.IS_RIVER, 0.4F, Aspect.WATER, false, 0.0F);
        reg(Tags.Biomes.IS_WET, 0.4F, Aspect.WATER, false, 0.0F);
        reg(Tags.Biomes.IS_LUSH, 0.5F, Aspect.WATER, true, 0.5F);
        reg(Tags.Biomes.IS_HOT, 0.33F, Aspect.FIRE, false, 0.0F);
        reg(Tags.Biomes.IS_DRY, 0.25F, Aspect.FIRE, false, 0.0F);
        reg(Tags.Biomes.IS_NETHER, 0.125F, Aspect.FIRE, false, 0.0F);
        reg(Tags.Biomes.IS_BADLANDS, 0.33F, Aspect.FIRE, false, 0.0F);            // MESA
        reg(Tags.Biomes.IS_SPOOKY, 0.5F, Aspect.FIRE, false, 0.0F);
        reg(Tags.Biomes.IS_DENSE_VEGETATION, 0.4F, Aspect.ORDER, false, 0.0F);    // DENSE
        reg(Tags.Biomes.IS_SNOWY, 0.25F, Aspect.ORDER, false, 0.0F);
        reg(Tags.Biomes.IS_COLD, 0.25F, Aspect.ORDER, false, 0.0F);
        reg(Tags.Biomes.IS_MUSHROOM, 0.75F, Aspect.ORDER, false, 0.0F);
        reg(Tags.Biomes.IS_MAGICAL, 0.75F, Aspect.ORDER, true, 1.0F);
        reg(Tags.Biomes.IS_CONIFEROUS_TREE, 0.33F, Aspect.EARTH, true, 0.2F);     // CONIFEROUS
        reg(Tags.Biomes.IS_FOREST, 0.5F, Aspect.EARTH, true, 1.0F);
        reg(Tags.Biomes.IS_SANDY, 0.25F, Aspect.EARTH, false, 0.0F);
        reg(Tags.Biomes.IS_BEACH, 0.3F, Aspect.EARTH, false, 0.0F);
        reg(Tags.Biomes.IS_JUNGLE, 0.6F, Aspect.EARTH, false, 0.0F);
        reg(Tags.Biomes.IS_SAVANNA, 0.25F, Aspect.AIR, true, 0.2F);
        reg(Tags.Biomes.IS_MOUNTAIN, 0.3F, Aspect.AIR, false, 0.0F);
        reg(Tags.Biomes.IS_HILL, 0.33F, Aspect.AIR, false, 0.0F);                 // HILLS
        reg(Tags.Biomes.IS_PLAINS, 0.3F, Aspect.AIR, true, 0.2F);
        reg(Tags.Biomes.IS_END, 0.125F, Aspect.AIR, false, 0.0F);
        reg(Tags.Biomes.IS_DRY, 0.125F, Aspect.ENTROPY, false, 0.0F);
        reg(Tags.Biomes.IS_SPARSE_VEGETATION, 0.2F, Aspect.ENTROPY, false, 0.0F); // SPARSE
        reg(Tags.Biomes.IS_SWAMP, 0.5F, Aspect.ENTROPY, true, 0.2F);
        reg(Tags.Biomes.IS_WASTELAND, 0.125F, Aspect.ENTROPY, false, 0.0F);
        reg(Tags.Biomes.IS_DEAD, 0.1F, Aspect.ENTROPY, false, 0.0F);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static void reg(TagKey<Biome> tag, float aura, Aspect aspect, boolean greatwood, float chance) {
        BIOME_INFO.put(tag, new BiomeInfo(aura, aspect, greatwood, chance));
    }

    /**
     * 1.12: average aura level over all dictionary types of the biome. A type missing from the table
     * (RARE, VOID) threw and fell back to 0.5, so c:is_rare / c:is_void keep that fallback.
     * A biome without any known type gave NaN (= no aura) in 1.12; modern tags leave many biomes untagged
     * (caves, modded biomes), so they get the 0.5 fallback instead.
     */
    public static float getBiomeAuraModifier(Holder<Biome> biome) {
        if (biome.is(Tags.Biomes.IS_RARE) || biome.is(Tags.Biomes.IS_VOID)) return 0.5F;
        float sum = 0.0F;
        int count = 0;
        for (Map.Entry<TagKey<Biome>, BiomeInfo> e : BIOME_INFO.entrySet()) {
            if (biome.is(e.getKey())) {
                sum += e.getValue().auraLevel();
                count++;
            }
        }
        return count == 0 ? 0.5F : sum / count;
    }

    /**
     * Where Thaumcraft generates nothing but ores (levels 0 to 2 of the 1.12 biome and dimension blacklists, which other
     * mods filled with messages; now there are tags for biomes and for dimension types).
     */
    public static boolean isBlacklisted(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).is(BLACKLIST) || isDimension(level, DIMENSION_BLACKLIST) || hasNoOres(level, pos);
    }

    public static boolean isOuterLands(LevelAccessor level) {
        return level instanceof ServerLevelAccessor server ? isOuter(server.getLevel()) : level instanceof Level client && isOuter(client);
    }

    private static boolean isOuter(Level level) {
        return level.dimension().identifier().toString().equals(ModConfig.OUTER_DIM.get());
    }

    /** Any level of the 1.12 blacklist of dimensions. */
    public static boolean isDimensionBlacklisted(LevelReader level) {
        return isDimension(level, DIMENSION_BLACKLIST) || isDimension(level, DIMENSION_ORE_BLACKLIST);
    }

    /** Levels 0 and 2: no ores and crystals either. */
    public static boolean hasNoOres(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).is(ORE_BLACKLIST) || isDimension(level, DIMENSION_ORE_BLACKLIST);
    }

    private static boolean isDimension(LevelReader level, TagKey<DimensionType> tag) {
        return level.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).wrapAsHolder(level.dimensionType()).is(tag);
    }

    /** 1.12 getRandomBiomeTag: the aspect of one random type of the biome, or null. */
    public static @Nullable Aspect getRandomBiomeTag(Holder<Biome> biome, RandomSource random) {
        var matches = BIOME_INFO.entrySet().stream().filter(e -> biome.is(e.getKey())).map(e -> e.getValue().tag()).toList();
        return matches.isEmpty() ? null : matches.get(random.nextInt(matches.size()));
    }

    /**
     * 1.12 getBiomeSupportsGreatwood returned the chance of the first greatwood type in BiomeDictionary's
     * (unordered) type set. That order is undefined, so the highest chance is used here instead.
     */
    public static float getBiomeSupportsGreatwood(Holder<Biome> biome) {
        float best = 0.0F;
        for (Map.Entry<TagKey<Biome>, BiomeInfo> e : BIOME_INFO.entrySet()) {
            if (e.getValue().greatwood() && biome.is(e.getKey())) best = Math.max(best, e.getValue().greatwoodChance());
        }
        return best;
    }

    private BiomeHandler() {}
}
