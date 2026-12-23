package thaumcraft.init;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.common.blocks.basic.BlockPillar;
import thaumcraft.common.blocks.devices.BlockPedestal;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock.Facing;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock.Part;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock;
import thaumcraft.common.lib.crafting.DustTriggerSimple;

/**
 * Port of the 1.12.2 {@code ConfigRecipes.initializeAlchemyRecipes} dust triggers (what Salis Mundus transmutes).
 * Which blocks count is datapack-driven through the {@code thaumcraft:salis_mundus/*} block tags.
 */
public final class ModDustTriggers {
    /** 1.12 target Blocks.CAULDRON, which included the filled cauldron (a separate block nowadays). */
    public static final TagKey<Block> MAKES_CRUCIBLE = tag("salis_mundus/crucible");

    /** 1.12 target Blocks.CRAFTING_TABLE and the "workbench" ore dictionary entry. */
    public static final TagKey<Block> MAKES_ARCANE_WORKBENCH = tag("salis_mundus/arcane_workbench");

    /** 1.12 target Blocks.BOOKSHELF. */
    public static final TagKey<Block> MAKES_THAUMONOMICON = tag("salis_mundus/thaumonomicon");


    /** The structures the Thaumonomicon shows, by the id its pages use. */
    public static final Map<Identifier, DustTriggerMultiblock> BLUEPRINTS = new LinkedHashMap<>();

    private ModDustTriggers() {}

    public static void init() {
        IDustTrigger.registerDustTrigger(new DustTriggerSimple("!gotdream", MAKES_THAUMONOMICON, ModItems.THAUMONOMICON));
        IDustTrigger.registerDustTrigger(new DustTriggerSimple("FIRSTSTEPS@1", MAKES_ARCANE_WORKBENCH, ModBlocks.ARCANE_WORKBENCH));
        infusionAltar("infusionaltar", "INFUSION", ModBlocks.STONE_ARCANE, ModBlocks.PILLAR_ARCANE, ModBlocks.PEDESTAL_ARCANE);
        // 1.12 asked for a pedestal with a redstone charge of 2 and 1 here, left over from when the pedestals shared one block
        infusionAltar("infusionaltarancient", "INFUSIONANCIENT", ModBlocks.STONE_ANCIENT, ModBlocks.PILLAR_ANCIENT, ModBlocks.PEDESTAL_ANCIENT);
        infusionAltar("infusionaltareldritch", "INFUSIONELDRITCH", ModBlocks.STONE_ELDRITCH_TILE, ModBlocks.PILLAR_ELDRITCH, ModBlocks.PEDESTAL_ELDRITCH);
        IDustTrigger.registerDustTrigger(new DustTriggerSimple("UNLOCKALCHEMY@1", MAKES_CRUCIBLE, ModBlocks.CRUCIBLE));
        infernalFurnace();
        golemPress();
        structure("thaumatorium", new DustTriggerMultiblock("THAUMATORIUM", new Part[][][] {
                {{new Part(ModBlocks.METAL_ALCHEMICAL, () -> ModBlocks.THAUMATORIUM_TOP.get().defaultBlockState(), Facing.PLAYER)}},
                {{new Part(ModBlocks.METAL_ALCHEMICAL, () -> ModBlocks.THAUMATORIUM.get().defaultBlockState(), Facing.PLAYER)}},
                {{new Part(ModBlocks.CRUCIBLE, null)}}}));
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path));
    }

    /** The runic matrix over a pedestal, with two blocks of stone on each corner that become a pillar. */
    private static void infusionAltar(String id, String research, Supplier<Block> stone, Supplier<BlockPillar> pillar, Supplier<BlockPedestal> pedestal) {
        Part matrix = new Part(ModBlocks.INFUSION_MATRIX, null);
        Part top = new Part(stone, Blocks.AIR::defaultBlockState);
        Part centre = new Part(pedestal, null);
        DustTriggerMultiblock trigger = new DustTriggerMultiblock(research, new Part[][][] {
                {{null, null, null}, {null, matrix, null}, {null, null, null}},
                {{top, null, top}, {null, null, null}, {top, null, top}},
                {{pillar(stone, pillar, Direction.EAST), null, pillar(stone, pillar, Direction.NORTH)},
                        {null, centre, null},
                        {pillar(stone, pillar, Direction.SOUTH), null, pillar(stone, pillar, Direction.WEST)}}
        });
        structure(id, trigger);
    }

    /** A cube of nether brick and obsidian around lava, with iron bars in front. */
    private static void infernalFurnace() {
        Part brick = new Part(() -> Blocks.NETHER_BRICKS, () -> ModBlocks.PLACEHOLDER_BRICK.get().defaultBlockState());
        Part obsidian = new Part(() -> Blocks.OBSIDIAN, () -> ModBlocks.PLACEHOLDER_OBSIDIAN.get().defaultBlockState());
        Part bars = new Part(() -> Blocks.IRON_BARS, Blocks.AIR::defaultBlockState);
        Part lava = new Part(() -> Blocks.LAVA, () -> ModBlocks.INFERNAL_FURNACE.get().defaultBlockState(), Facing.AGAINST);
        structure("infernalfurnace", new DustTriggerMultiblock("INFERNALFURNACE", new Part[][][] {
                {{brick, obsidian, brick}, {obsidian, null, obsidian}, {brick, obsidian, brick}},
                {{brick, obsidian, brick}, {obsidian, lava, obsidian}, {brick, bars, brick}},
                {{brick, obsidian, brick}, {obsidian, obsidian, obsidian}, {brick, obsidian, brick}}}));
    }

    /** A piston that looks up under iron bars, and around it a cauldron, an anvil and a stone table. */
    private static void golemPress() {
        Part bars = new Part(() -> Blocks.IRON_BARS, () -> ModBlocks.PLACEHOLDER_BARS.get().defaultBlockState());
        // the filled and the damaged ones were states of the same block in 1.12
        Part cauldron = new Part(state -> state.is(MAKES_CRUCIBLE), Blocks.CAULDRON::defaultBlockState,
                () -> ModBlocks.PLACEHOLDER_CAULDRON.get().defaultBlockState(), Facing.KEPT);
        Part anvil = new Part(state -> state.is(BlockTags.ANVIL), Blocks.ANVIL::defaultBlockState,
                () -> ModBlocks.PLACEHOLDER_ANVIL.get().defaultBlockState(), Facing.KEPT);
        BlockState up = Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP);
        Part piston = new Part(state -> state == up, () -> up, () -> ModBlocks.GOLEM_BUILDER.get().defaultBlockState(), Facing.ALONG);
        Part table = new Part(ModBlocks.TABLE_STONE, () -> ModBlocks.PLACEHOLDER_TABLE.get().defaultBlockState());
        structure("golempress", new DustTriggerMultiblock("MINDCLOCKWORK", new Part[][][] {
                {{null, null}, {bars, null}},
                {{cauldron, anvil}, {piston, table}}}));
    }

    private static void structure(String id, DustTriggerMultiblock trigger) {
        IDustTrigger.registerDustTrigger(trigger);
        BLUEPRINTS.put(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, id), trigger);
    }

    private static Part pillar(Supplier<Block> stone, Supplier<BlockPillar> pillar, Direction facing) {
        return new Part(stone, () -> pillar.get().defaultBlockState().setValue(BlockPillar.FACING, facing));
    }
}
