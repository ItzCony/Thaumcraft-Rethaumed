package thaumcraft.init;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.objects.WorldGenCrystals;
import thaumcraft.common.world.objects.WorldGenGreatwoodTrees;
import thaumcraft.common.world.objects.WorldGenMagicalForest;
import thaumcraft.common.world.objects.WorldGenSilverwoodTrees;
import thaumcraft.common.world.objects.WorldGenSurface;
import thaumcraft.common.world.objects.WorldGenVegetation;

/**
 * World generation features (1.12 ThaumcraftWorldGenerator). The ores use a vanilla feature; how often and where
 * everything generates is in {@code data/thaumcraft/worldgen} and {@code data/thaumcraft/neoforge/biome_modifier}.
 */
public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Thaumcraft.MODID);

    public static final Supplier<Feature<CountConfiguration>> CRYSTALS = FEATURES.register("crystals",
            () -> new WorldGenCrystals(CountConfiguration.CODEC));

    /** Grown from saplings: no spiders, no flowers. */
    public static final Supplier<Feature<NoneFeatureConfiguration>> GREATWOOD = feature("greatwood",
            (level, random, pos) -> new WorldGenGreatwoodTrees(level, random, false).generate(pos));
    public static final Supplier<Feature<NoneFeatureConfiguration>> SILVERWOOD = feature("silverwood",
            (level, random, pos) -> new WorldGenSilverwoodTrees(level, random, false).generate(pos));
    /** Natural trees and flowers, once per chunk. */
    public static final Supplier<Feature<NoneFeatureConfiguration>> VEGETATION = feature("vegetation", WorldGenVegetation::generate);
    public static final Supplier<Feature<NoneFeatureConfiguration>> MAGICAL_FOREST_TREE = feature("magical_forest_tree", WorldGenMagicalForest::generateTree);
    public static final Supplier<Feature<NoneFeatureConfiguration>> AMBIENT_GRASS = feature("ambient_grass", WorldGenMagicalForest::generateAmbientGrass);
    public static final Supplier<Feature<NoneFeatureConfiguration>> VISHROOM = feature("vishroom", WorldGenMagicalForest::generateVishroom);
    /** Once per chunk too. */
    public static final Supplier<Feature<NoneFeatureConfiguration>> SURFACE = feature("surface", WorldGenSurface::generate);

    private interface Generator {
        boolean generate(WorldGenLevel level, RandomSource random, BlockPos pos);
    }

    private static Supplier<Feature<NoneFeatureConfiguration>> feature(String name, Generator generator) {
        return FEATURES.register(name, () -> new Feature<NoneFeatureConfiguration>(NoneFeatureConfiguration.CODEC) {
            @Override
            public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
                return generator.generate(context.level(), context.random(), context.origin());
            }
        });
    }

    private ModFeatures() {}
}
