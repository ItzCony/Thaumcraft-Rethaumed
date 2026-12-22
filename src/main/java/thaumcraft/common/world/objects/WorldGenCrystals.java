package thaumcraft.common.world.objects;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.neoforged.neoforge.registries.DeferredBlock;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;

/**
 * Crystal part of 1.12.2 ThaumcraftWorldGenerator.generateOres. Runs once per chunk and tries {@code count} clusters,
 * because the limit of {@link #MAX_CRYSTALS} spikes counts for the whole chunk. A third of the clusters
 * takes the aspect of the biome.
 */
public class WorldGenCrystals extends Feature<CountConfiguration> {
    private static final int MAX_CRYSTALS = 64;
    private static final List<DeferredBlock<BlockCrystal>> PRIMAL = List.of(ModBlocks.CRYSTAL_AER, ModBlocks.CRYSTAL_IGNIS,
            ModBlocks.CRYSTAL_AQUA, ModBlocks.CRYSTAL_TERRA, ModBlocks.CRYSTAL_ORDO, ModBlocks.CRYSTAL_PERDITIO);

    public WorldGenCrystals(Codec<CountConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<CountConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        if (!ModConfig.GENERATE_CRYSTALS.get() || BiomeHandler.hasNoOres(level, context.origin())) {
            return false;
        }
        int spikes = 0;
        float density = ModConfig.ORE_DENSITY.get() / 100.0F;
        int tries = Math.round(context.config().count().sample(random) * density);
        for (int i = 0; i < tries && spikes <= Math.round(MAX_CRYSTALS * density); i++) {
            int x = context.origin().getX() + 2 + random.nextInt(13);
            int z = context.origin().getZ() + 2 + random.nextInt(13);
            int minY = level.getMinY();
            int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - minY;
            BlockPos center = new BlockPos(x, minY + random.nextInt(Math.max(5, height - 5)), z);
            BlockCrystal crystal = pickCrystal(level, center, random);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                if (random.nextInt(3) != 0 && !level.isOutsideBuildHeight(pos) && crystal.canGrowInto(level, pos)) {
                    int size = 1 + random.nextInt(3);
                    level.setBlock(pos, crystal.stateFor(level, pos, size, 1), Block.UPDATE_CLIENTS);
                    spikes += size;
                }
            }
        }
        return spikes > 0;
    }

    private static BlockCrystal pickCrystal(WorldGenLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            Aspect aspect = BiomeHandler.getRandomBiomeTag(level.getBiome(pos), random);
            for (DeferredBlock<BlockCrystal> crystal : PRIMAL) {
                if (crystal.get().aspect == aspect) return crystal.get();
            }
        }
        return PRIMAL.get(random.nextInt(PRIMAL.size())).get();
    }
}
