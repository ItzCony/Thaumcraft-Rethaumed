package thaumcraft.common.world.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 WorldGenMound: a barrow with two spawners, a crypt under it, and a chest there that may be a trap. Its blocks are
 * in {@code data/thaumcraft/structure/mound.nbt}; here is where it stands and what is left to chance.
 */
public final class WorldGenMound {
    private static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "mound");
    private static final int SIZE = 18;
    /** From the floor of the crypt to the ground around the barrow. */
    private static final int GROUND = 9;

    private WorldGenMound() {}

    /** @param surface the first free block above the ground, at the north western corner */
    public static boolean generate(WorldGenLevel level, RandomSource random, BlockPos surface) {
        if (!isGround(level, surface.offset(SIZE / 2, 0, SIZE / 2)) || !isGround(level, surface) || !isGround(level, surface.offset(SIZE, 0, 0))
                || !isGround(level, surface.offset(SIZE, 0, SIZE)) || !isGround(level, surface.offset(0, 0, SIZE))) {
            return false;
        }
        BlockPos pos = surface.below(GROUND);
        level.getLevel().getServer().getStructureManager().getOrCreate(TEMPLATE)
                .placeInWorld(level, pos, pos, new StructurePlaceSettings().setRandom(random), random, Block.UPDATE_CLIENTS);
        level.setBlock(pos.offset(9, 1, 7), loot(random), Block.UPDATE_CLIENTS);
        level.setBlock(pos.offset(9, 1, 11), loot(random), Block.UPDATE_CLIENTS);

        boolean trap = random.nextInt(3) == 0;
        BlockPos chest = pos.offset(10, 1, 9);
        level.setBlock(chest, (trap ? Blocks.TRAPPED_CHEST : Blocks.CHEST).defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        if (trap) {
            level.setBlock(chest.below(2), Blocks.TNT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        RandomizableContainer.setBlockEntityLootTable(level, random, chest, BuiltInLootTables.SIMPLE_DUNGEON);
        return true;
    }

    /** Whether the ground is at most one block lower or two higher than at the corner. Leaf litter is newer than 1.12 and does not count. */
    private static boolean isGround(WorldGenLevel level, BlockPos pos) {
        for (int up = 0; up < 3; up++) {
            if (level.getBlockState(pos.above(up)).isAir()) {
                BlockPos top = pos.above(up - 1);
                BlockState state = level.getBlockState(top);
                return isSoil(state)
                        || (state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LEAF_LITTER)) && isSoil(level.getBlockState(top.below()));
            }
        }
        return false;
    }

    /** Diorite, andesite and granite were kinds of stone, coarse dirt and podzol kinds of dirt. */
    private static boolean isSoil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL)
                || state.is(Blocks.STONE) || state.is(Blocks.GRANITE) || state.is(Blocks.DIORITE) || state.is(Blocks.ANDESITE);
    }

    private static BlockState loot(RandomSource random) {
        float rarity = random.nextFloat();
        boolean crate = random.nextFloat() < 0.3F;
        return (rarity < 0.1F ? crate ? ModBlocks.LOOT_CRATE_RARE : ModBlocks.LOOT_URN_RARE
                : rarity < 0.33F ? crate ? ModBlocks.LOOT_CRATE_UNCOMMON : ModBlocks.LOOT_URN_UNCOMMON
                : crate ? ModBlocks.LOOT_CRATE_COMMON : ModBlocks.LOOT_URN_COMMON).get().defaultBlockState();
    }
}
