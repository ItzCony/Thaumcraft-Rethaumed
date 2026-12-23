package thaumcraft.common.world.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;

/** Port of 1.12.2 ThaumcraftWorldGenerator.generateVegetation and WorldGenCustomFlowers. Runs once per chunk. */
public final class WorldGenVegetation {
    private WorldGenVegetation() {}

    public static boolean generate(WorldGenLevel level, RandomSource random, BlockPos chunk) {
        if (!ModConfig.GENERATE_TREES.get() || BiomeHandler.isBlacklisted(level, chunk)
                || level.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource) {
            return false;
        }
        boolean placed = false;
        if (random.nextInt(80) == 3) {
            placed |= generateSilverwood(level, random, surface(level, treeSpot(random, chunk)));
        }
        if (random.nextInt(25) == 7) {
            placed |= generateGreatwood(level, random, surface(level, treeSpot(random, chunk)));
        }

        // 1.12 asked for a biome with sand on top; 26.1 biomes do not know their surface
        BlockPos pos = surface(level, chunk.offset(8, 0, 8));
        if (level.getBlockState(pos.below()).is(BlockTags.SAND)
                && level.getBiome(pos).value().getBaseTemperature() > 1.0F
                && random.nextInt(30) == 0) {
            placed |= generateFlowers(level, random, pos, ModBlocks.CINDERPEARL.get());
        }
        return placed;
    }

    private static BlockPos treeSpot(RandomSource random, BlockPos chunk) {
        return chunk.offset(random.nextIntBetweenInclusive(4, 12), 0, random.nextIntBetweenInclusive(4, 12));
    }

    private static BlockPos surface(WorldGenLevel level, BlockPos pos) {
        return pos.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()));
    }

    /** 1.12 also always allowed the forest hills and birch forest hills, which are gone. */
    private static boolean generateSilverwood(WorldGenLevel level, RandomSource random, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        return (BiomeHandler.getBiomeSupportsGreatwood(biome) / 2.0F > random.nextFloat() || biome.is(Tags.Biomes.IS_MAGICAL) && !biome.is(BiomeHandler.MAGICAL_FOREST))
                && new WorldGenSilverwoodTrees(level, random, true).generate(pos);
    }

    private static boolean generateGreatwood(WorldGenLevel level, RandomSource random, BlockPos pos) {
        return BiomeHandler.getBiomeSupportsGreatwood(level.getBiome(pos)) > random.nextFloat()
                && new WorldGenGreatwoodTrees(level, random, random.nextInt(8) == 0).generate(pos);
    }

    static boolean generateFlowers(WorldGenLevel level, RandomSource random, BlockPos center, Block flower) {
        boolean placed = false;
        for (int i = 0; i < 18; i++) {
            BlockPos pos = center.offset(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4),
                    random.nextInt(8) - random.nextInt(8));
            BlockState soil = level.getBlockState(pos.below());
            if (level.getBlockState(pos).isAir() && (soil.is(Blocks.GRASS_BLOCK) || soil.is(BlockTags.SAND))
                    && flower.defaultBlockState().canSurvive(level, pos)) {
                level.setBlock(pos, flower.defaultBlockState(), Block.UPDATE_CLIENTS);
                placed = true;
            }
        }
        return placed;
    }
}
