package thaumcraft.common.lib.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.Thaumcraft;

/** Port of 1.12.2 CropUtils, what the lamp of growth asks. */
public final class CropUtils {
    /** 1.12 inter-mod messages "harvestStandardCrop" and "harvestStackedCrop": what golems harvest whenever they see it. */
    public static final TagKey<Block> STANDARD_CROPS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "standard_crops"));
    /** The same, but the lowest one stays. */
    public static final TagKey<Block> STACKED_CROPS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "stacked_crops"));
    /** 1.12 inter-mod message "lampBlacklist": plants that the lamp of growth leaves alone. */
    public static final TagKey<Block> LAMP_BLACKLIST =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "lamp_blacklist"));

    /**
     * 1.12 TileLampGrowth.isPlant asked for the materials plant and cactus, or anything bone meal works on but grass blocks.
     * The full blocks are the grass, moss and nylium of today.
     */
    public static boolean isPlant(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        boolean plant = block instanceof BonemealableBlock || block instanceof VegetationBlock && block != Blocks.DEAD_BUSH
                || block == Blocks.CACTUS || block == Blocks.SUGAR_CANE || block == Blocks.CHORUS_PLANT || block == Blocks.CHORUS_FLOWER;
        return plant && !state.isCollisionShapeFullBlock(level, pos);
    }

    public static boolean isGrownCrop(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof BonemealableBlock plant && !(block instanceof StemBlock) && !plant.isValidBonemealTarget(level, pos, state)) {
            return true;
        }
        if (state.is(STACKED_CROPS)) { // the parts above the first
            return level.getBlockState(pos.below()).is(block);
        }
        return block instanceof CropBlock crop && crop.isMaxAge(state) || state.is(STANDARD_CROPS)
                || block == Blocks.NETHER_WART && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
    }

    public static boolean doesLampGrow(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).is(LAMP_BLACKLIST);
    }

    /** 1.12 ThaumcraftApi.getSeed: what grows into it. Empty when there is nothing to plant. */
    public static ItemStack getSeed(Block block) {
        return block instanceof CropBlock || block == Blocks.NETHER_WART || block == Blocks.COCOA ? new ItemStack(block) : ItemStack.EMPTY;
    }

    private CropUtils() {}
}
