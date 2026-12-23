package thaumcraft.common.world.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 BiomeGenMagicalForest.decorate: what vanilla has no feature for. How often it comes, and the rest of what grows
 * there, is in {@code data/thaumcraft/worldgen/placed_feature/magical_forest}.
 */
public final class WorldGenMagicalForest {
    private WorldGenMagicalForest() {}

    public static boolean generateTree(WorldGenLevel level, RandomSource random, BlockPos pos) {
        WorldGenTreeTC tree;
        if (random.nextInt(18) == 0) {
            tree = new WorldGenSilverwoodTrees(level, random, 8, 5, true);
        } else if (random.nextInt(12) == 0) {
            tree = new WorldGenGreatwoodTrees(level, random, random.nextInt(8) == 0);
        } else {
            tree = new WorldGenBigMagicTree(level, random);
        }
        return tree.generate(pos);
    }

    /** One block of the grass that makes motes, once per chunk. */
    public static boolean generateAmbientGrass(WorldGenLevel level, RandomSource random, BlockPos chunk) {
        for (int i = 0; i < 3; i++) {
            BlockPos pos = grassBelow(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, chunk.offset(4 + random.nextInt(8), 0, 4 + random.nextInt(8))));
            if (level.getBlockState(pos).is(Blocks.GRASS_BLOCK) && level.getBiome(pos).is(BiomeHandler.MAGICAL_FOREST)) {
                level.setBlock(pos, ModBlocks.GRASS_AMBIENT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                return true;
            }
        }
        return false;
    }

    /** Vishrooms grow next to trees. */
    public static boolean generateVishroom(WorldGenLevel level, RandomSource random, BlockPos surface) {
        BlockPos grass = grassBelow(level, surface);
        BlockPos pos = grass.above();
        return level.getBlockState(grass).is(Blocks.GRASS_BLOCK) && level.getBlockState(pos).canBeReplaced() && isNextToWood(level, pos)
                && level.setBlock(pos, ModBlocks.VISHROOM.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static BlockPos grassBelow(WorldGenLevel level, BlockPos pos) {
        while (pos.getY() > level.getMinY() && !level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
            pos = pos.below();
        }
        return pos;
    }

    private static boolean isNextToWood(WorldGenLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (!near.equals(pos) && BlockUtils.isWoodLog(level.getBlockState(near))) {
                return true;
            }
        }
        return false;
    }
}
