package thaumcraft.init;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.objects.WorldGenCrystals;

/**
 * World generation features (1.12 ThaumcraftWorldGenerator). The ores use a vanilla feature; how often and where
 * everything generates is in {@code data/thaumcraft/worldgen} and {@code data/thaumcraft/neoforge/biome_modifier}.
 */
public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Thaumcraft.MODID);

    public static final Supplier<Feature<CountConfiguration>> CRYSTALS = FEATURES.register("crystals",
            () -> new WorldGenCrystals(CountConfiguration.CODEC));

    private ModFeatures() {}
}
