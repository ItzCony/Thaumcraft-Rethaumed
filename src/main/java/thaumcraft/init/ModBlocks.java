package thaumcraft.init;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.blocks.basic.BlockBannerTC;
import thaumcraft.common.blocks.basic.BlockCandle;
import thaumcraft.common.blocks.basic.BlockPavingStone;
import thaumcraft.common.blocks.basic.BlockPavingStoneBarrier;
import thaumcraft.common.blocks.basic.BlockPillar;
import thaumcraft.common.blocks.basic.BlockPlanksTC;
import thaumcraft.common.blocks.basic.BlockSlabTC;
import thaumcraft.common.blocks.basic.BlockStairsTC;
import thaumcraft.common.blocks.basic.BlockTable;
import thaumcraft.common.blocks.crafting.BlockArcaneWorkbench;
import thaumcraft.common.blocks.crafting.BlockArcaneWorkbenchCharger;
import thaumcraft.common.blocks.crafting.BlockCrucible;
import thaumcraft.common.blocks.crafting.BlockFocalManipulator;
import thaumcraft.common.blocks.crafting.BlockGolemBuilder;
import thaumcraft.common.blocks.crafting.BlockInfusionMatrix;
import thaumcraft.common.blocks.crafting.BlockPatternCrafter;
import thaumcraft.common.blocks.crafting.BlockResearchTable;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.blocks.crafting.BlockVoidSiphon;
import thaumcraft.common.blocks.devices.BlockArcaneEar;
import thaumcraft.common.blocks.devices.BlockBellows;
import thaumcraft.common.blocks.devices.BlockBrainBox;
import thaumcraft.common.blocks.devices.BlockCondenser;
import thaumcraft.common.blocks.devices.BlockCondenserLattice;
import thaumcraft.common.blocks.devices.BlockDioptra;
import thaumcraft.common.blocks.devices.BlockHungryChest;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.common.blocks.devices.BlockInlay;
import thaumcraft.common.blocks.devices.BlockJarBrain;
import thaumcraft.common.blocks.devices.BlockLamp;
import thaumcraft.common.blocks.devices.BlockLevitator;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.blocks.devices.BlockPedestal;
import thaumcraft.common.blocks.devices.BlockPotionSprayer;
import thaumcraft.common.blocks.devices.BlockRechargePedestal;
import thaumcraft.common.blocks.devices.BlockRedstoneRelay;
import thaumcraft.common.blocks.devices.BlockSpa;
import thaumcraft.common.blocks.devices.BlockStabilizer;
import thaumcraft.common.blocks.devices.BlockVisBattery;
import thaumcraft.common.blocks.devices.BlockVisGenerator;
import thaumcraft.common.blocks.devices.BlockWaterJug;
import thaumcraft.common.blocks.essentia.BlockAlembic;
import thaumcraft.common.blocks.essentia.BlockCentrifuge;
import thaumcraft.common.blocks.essentia.BlockEssentiaTransport;
import thaumcraft.common.blocks.essentia.BlockJar;
import thaumcraft.common.blocks.essentia.BlockSmelter;
import thaumcraft.common.blocks.essentia.BlockSmelterAttachment;
import thaumcraft.common.blocks.essentia.BlockTube;
import thaumcraft.common.blocks.misc.BlockArcaneRail;
import thaumcraft.common.blocks.misc.BlockBarrier;
import thaumcraft.common.blocks.misc.BlockEffect;
import thaumcraft.common.blocks.misc.BlockFluidDeath;
import thaumcraft.common.blocks.misc.BlockFluidPure;
import thaumcraft.common.blocks.misc.BlockGlimmer;
import thaumcraft.common.blocks.misc.BlockHole;
import thaumcraft.common.blocks.misc.BlockNitor;
import thaumcraft.common.blocks.misc.BlockPlaceholder;
import thaumcraft.common.blocks.world.BlockGrassAmbient;
import thaumcraft.common.blocks.world.BlockLoot;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.blocks.world.plants.BlockLeavesTC;
import thaumcraft.common.blocks.world.plants.BlockLogsTC;
import thaumcraft.common.blocks.world.plants.BlockPlantCinderpearl;
import thaumcraft.common.blocks.world.plants.BlockPlantShimmerleaf;
import thaumcraft.common.blocks.world.plants.BlockPlantVishroom;
import thaumcraft.common.blocks.world.plants.BlockSaplingTC;
import thaumcraft.common.blocks.world.taint.BlockFluxGoo;
import thaumcraft.common.blocks.world.taint.BlockTaint;
import thaumcraft.common.blocks.world.taint.BlockTaintFeature;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.common.blocks.world.taint.BlockTaintLog;
import thaumcraft.common.tiles.devices.TileLamp;
import thaumcraft.common.tiles.devices.TileLampArcane;
import thaumcraft.common.tiles.devices.TileLampFertility;
import thaumcraft.common.tiles.devices.TileLampGrowth;
import thaumcraft.common.tiles.devices.TileMirror;
import thaumcraft.common.tiles.devices.TileMirrorEssentia;
import thaumcraft.common.tiles.essentia.TileEssentiaTransfuser;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;
import thaumcraft.common.tiles.essentia.TileTubeFilter;
import thaumcraft.common.tiles.essentia.TileTubeOneway;
import thaumcraft.common.tiles.essentia.TileTubeRestrict;
import thaumcraft.common.tiles.essentia.TileTubeValve;

/**
 * Port of 1.12.2 ConfigBlocks / BlocksTC. Registration order follows ConfigBlocks (= creative tab order).
 * Strength conversion: 1.12 kept resistance*3 internally and divided by 5, so modern explosion
 * resistance = max(setResistance * 0.6, hardness).
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Thaumcraft.MODID);

    // ---- property presets (1.12 materials) ----
    private static Properties rock(Properties p) {
        return p.mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM);
    }

    /** Material.ROCK, BlockStoneTC: hardness 2, resistance 10 -> (2.0, 6.0); any pickaxe. */
    private static Properties stone(Properties p) {
        return rock(p).requiresCorrectToolForDrops()
                .strength(2.0F, 6.0F).sound(SoundType.STONE);
    }

    /** Material.IRON, BlockMetalTC: hardness 4, resistance 10 -> (4.0, 6.0). */
    private static Properties metal(Properties p) {
        return p.mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(4.0F, 6.0F).sound(SoundType.METAL);
    }

    /** Material.GLASS, BlockTranslucent: hardness 0.5 -> (0.5, 0.5); harvestable by hand. */
    private static Properties amber(Properties p) {
        return p.mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.HAT).strength(0.5F)
                .sound(SoundType.STONE).noOcclusion();
    }

    /** Material.WOOD, BlockPlanksTC: hardness 2 -> (2.0, 2.0). */
    private static Properties planks(Properties p) {
        return p.mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava();
    }

    /** Material.WOOD, BlockLogsTC: hardness 2, resistance 5 -> (2.0, 3.0). */
    private static Properties log(Properties p) {
        return p.mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava();
    }

    /** Vanilla BlockLeaves (hardness 0.2) translated to modern leaves behaviour. */
    private static Properties leaves(Properties p, MapColor color) {
        return p.mapColor(color).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                .isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                .ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false);
    }

    private static Properties sapling(Properties p) {
        return p.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    /** BlockOreTC: resistance 5 -> 3.0. */
    private static Properties ore(Properties p, float hardness) {
        return p.mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(hardness, 3.0F).sound(SoundType.STONE);
    }

    // ---- ores ----
    public static final DeferredBlock<DropExperienceBlock> ORE_AMBER = BLOCKS.registerBlock("ore_amber",
            p -> new DropExperienceBlock(UniformInt.of(1, 4), p), p -> ore(p, 1.5F));
    public static final DeferredBlock<DropExperienceBlock> ORE_CINNABAR = BLOCKS.registerBlock("ore_cinnabar",
            p -> new DropExperienceBlock(ConstantInt.ZERO, p), p -> ore(p, 2.0F));
    public static final DeferredBlock<DropExperienceBlock> ORE_QUARTZ = BLOCKS.registerBlock("ore_quartz",
            p -> new DropExperienceBlock(UniformInt.of(1, 4), p), p -> ore(p, 3.0F));
    // ---- vis crystals ----
    public static final DeferredBlock<BlockCrystal> CRYSTAL_AER = crystal("crystal_aer", Aspect.AIR);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_IGNIS = crystal("crystal_ignis", Aspect.FIRE);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_AQUA = crystal("crystal_aqua", Aspect.WATER);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_TERRA = crystal("crystal_terra", Aspect.EARTH);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_ORDO = crystal("crystal_ordo", Aspect.ORDER);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_PERDITIO = crystal("crystal_perditio", Aspect.ENTROPY);
    public static final DeferredBlock<BlockCrystal> CRYSTAL_VITIUM = crystal("crystal_vitium", Aspect.FLUX);

    /** Material.GLASS, hardness 0.25, light value 1, no collision. */
    private static DeferredBlock<BlockCrystal> crystal(String name, Aspect aspect) {
        return BLOCKS.registerBlock(name, p -> new BlockCrystal(aspect, p), p -> p.mapColor(MapColor.NONE).strength(0.25F).randomTicks()
                .sound(ModSounds.CRYSTAL_TYPE).noOcclusion().noCollision().lightLevel(state -> 1));
    }

    // ---- stone ----
    public static final DeferredBlock<Block> STONE_ARCANE = BLOCKS.registerSimpleBlock("stone_arcane", ModBlocks::stone);
    public static final DeferredBlock<Block> STONE_ARCANE_BRICK = BLOCKS.registerSimpleBlock("stone_arcane_brick", ModBlocks::stone);
    public static final DeferredBlock<Block> STONE_ANCIENT = BLOCKS.registerSimpleBlock("stone_ancient", ModBlocks::stone);
    public static final DeferredBlock<Block> STONE_ANCIENT_TILE = BLOCKS.registerSimpleBlock("stone_ancient_tile", ModBlocks::stone);
    /** 1.12: hardness -1 (unbreakable), resistance unchanged (6.0); wither/dragon-immune via tags. */
    public static final DeferredBlock<Block> STONE_ANCIENT_ROCK = BLOCKS.registerSimpleBlock("stone_ancient_rock",
            p -> stone(p).strength(-1.0F, 6.0F));
    public static final DeferredBlock<Block> STONE_ANCIENT_GLYPHED = BLOCKS.registerSimpleBlock("stone_ancient_glyphed", ModBlocks::stone);
    public static final DeferredBlock<Block> STONE_ANCIENT_DOORWAY = BLOCKS.registerSimpleBlock("stone_ancient_doorway",
            p -> stone(p).strength(-1.0F, 6.0F));
    public static final DeferredBlock<Block> STONE_ELDRITCH_TILE = BLOCKS.registerSimpleBlock("stone_eldritch_tile",
            p -> stone(p).strength(15.0F, 600.0F));
    public static final DeferredBlock<Block> STONE_POROUS = BLOCKS.registerSimpleBlock("stone_porous",
            p -> stone(p).strength(1.0F, 3.0F));

    public static final DeferredBlock<BlockStairsTC> STAIRS_ARCANE = BLOCKS.registerBlock("stairs_arcane",
            p -> new BlockStairsTC(STONE_ARCANE.get().defaultBlockState(), false, p), ModBlocks::stone);
    public static final DeferredBlock<BlockStairsTC> STAIRS_ARCANE_BRICK = BLOCKS.registerBlock("stairs_arcane_brick",
            p -> new BlockStairsTC(STONE_ARCANE_BRICK.get().defaultBlockState(), false, p), ModBlocks::stone);
    public static final DeferredBlock<BlockStairsTC> STAIRS_ANCIENT = BLOCKS.registerBlock("stairs_ancient",
            p -> new BlockStairsTC(STONE_ANCIENT.get().defaultBlockState(), false, p), ModBlocks::stone);

    public static final DeferredBlock<BlockSlabTC> SLAB_ARCANE_STONE = BLOCKS.registerBlock("slab_arcane_stone",
            p -> new BlockSlabTC(false, p), ModBlocks::stone);
    public static final DeferredBlock<BlockSlabTC> SLAB_ARCANE_BRICK = BLOCKS.registerBlock("slab_arcane_brick",
            p -> new BlockSlabTC(false, p), ModBlocks::stone);
    public static final DeferredBlock<BlockSlabTC> SLAB_ANCIENT = BLOCKS.registerBlock("slab_ancient",
            p -> new BlockSlabTC(false, p), ModBlocks::stone);
    public static final DeferredBlock<BlockSlabTC> SLAB_ELDRITCH = BLOCKS.registerBlock("slab_eldritch",
            p -> new BlockSlabTC(false, p), ModBlocks::stone);

    // ---- trees ----
    public static final DeferredBlock<BlockSaplingTC> SAPLING_GREATWOOD = BLOCKS.registerBlock("sapling_greatwood",
            p -> new BlockSaplingTC(BlockSaplingTC.GREATWOOD, p), ModBlocks::sapling);
    public static final DeferredBlock<BlockSaplingTC> SAPLING_SILVERWOOD = BLOCKS.registerBlock("sapling_silverwood",
            p -> new BlockSaplingTC(BlockSaplingTC.SILVERWOOD, p), ModBlocks::sapling);
    public static final DeferredBlock<BlockLogsTC> LOG_GREATWOOD = BLOCKS.registerBlock("log_greatwood",
            BlockLogsTC::new, ModBlocks::log);
    public static final DeferredBlock<BlockLogsTC> LOG_SILVERWOOD = BLOCKS.registerBlock("log_silverwood",
            BlockLogsTC::new, p -> log(p).lightLevel(s -> 5));
    public static final DeferredBlock<BlockLeavesTC> LEAVES_GREATWOOD = BLOCKS.registerBlock("leaves_greatwood",
            p -> new BlockLeavesTC(false, p), p -> leaves(p, MapColor.PLANT));
    public static final DeferredBlock<BlockLeavesTC> LEAVES_SILVERWOOD = BLOCKS.registerBlock("leaves_silverwood",
            p -> new BlockLeavesTC(true, p), p -> leaves(p, MapColor.COLOR_LIGHT_BLUE));

    public static final DeferredBlock<BlockPlantShimmerleaf> SHIMMERLEAF = BLOCKS.registerBlock("shimmerleaf",
            BlockPlantShimmerleaf::new, p -> plant(p, 6));
    public static final DeferredBlock<BlockPlantCinderpearl> CINDERPEARL = BLOCKS.registerBlock("cinderpearl",
            BlockPlantCinderpearl::new, p -> plant(p, 7));
    public static final DeferredBlock<BlockPlantVishroom> VISHROOM = BLOCKS.registerBlock("vishroom",
            BlockPlantVishroom::new, p -> plant(p, 6));
    public static final DeferredBlock<BlockGrassAmbient> GRASS_AMBIENT = BLOCKS.registerBlock("grass_ambient",
            BlockGrassAmbient::new, p -> p.mapColor(MapColor.GRASS).randomTicks().strength(0.6F).sound(SoundType.GRAVEL));

    private static Properties plant(Properties p, int light) {
        return p.mapColor(MapColor.PLANT).noCollision().instabreak().sound(SoundType.GRASS).lightLevel(s -> light)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<BlockPlanksTC> PLANK_GREATWOOD = BLOCKS.registerBlock("plank_greatwood",
            BlockPlanksTC::new, ModBlocks::planks);
    public static final DeferredBlock<BlockPlanksTC> PLANK_SILVERWOOD = BLOCKS.registerBlock("plank_silverwood",
            BlockPlanksTC::new, ModBlocks::planks);
    public static final DeferredBlock<BlockStairsTC> STAIRS_GREATWOOD = BLOCKS.registerBlock("stairs_greatwood",
            p -> new BlockStairsTC(PLANK_GREATWOOD.get().defaultBlockState(), true, p), ModBlocks::planks);
    public static final DeferredBlock<BlockStairsTC> STAIRS_SILVERWOOD = BLOCKS.registerBlock("stairs_silverwood",
            p -> new BlockStairsTC(PLANK_SILVERWOOD.get().defaultBlockState(), true, p), ModBlocks::planks);
    /** 1.12: hardness 1.2 / resistance 2 -> (1.2, 1.2); silverwood hardness 1.0 -> (1.0, 1.2). */
    public static final DeferredBlock<BlockSlabTC> SLAB_GREATWOOD = BLOCKS.registerBlock("slab_greatwood",
            p -> new BlockSlabTC(true, p), p -> planks(p).strength(1.2F, 1.2F));
    public static final DeferredBlock<BlockSlabTC> SLAB_SILVERWOOD = BLOCKS.registerBlock("slab_silverwood",
            p -> new BlockSlabTC(true, p), p -> planks(p).strength(1.0F, 1.2F));

    // ---- amber / metal ----
    public static final DeferredBlock<TransparentBlock> AMBER_BLOCK = BLOCKS.registerBlock("amber_block",
            TransparentBlock::new, ModBlocks::amber);
    public static final DeferredBlock<TransparentBlock> AMBER_BRICK = BLOCKS.registerBlock("amber_brick",
            TransparentBlock::new, ModBlocks::amber);

    /** 1.12 BlockLoot: hardness 0.15, crates of wood and urns of stone, no tool needed. */
    public static final DeferredBlock<BlockLoot> LOOT_CRATE_COMMON = crate("loot_crate_common", 0);
    public static final DeferredBlock<BlockLoot> LOOT_CRATE_UNCOMMON = crate("loot_crate_uncommon", 1);
    public static final DeferredBlock<BlockLoot> LOOT_CRATE_RARE = crate("loot_crate_rare", 2);
    public static final DeferredBlock<BlockLoot> LOOT_URN_COMMON = urn("loot_urn_common", 0);
    public static final DeferredBlock<BlockLoot> LOOT_URN_UNCOMMON = urn("loot_urn_uncommon", 1);
    public static final DeferredBlock<BlockLoot> LOOT_URN_RARE = urn("loot_urn_rare", 2);

    private static DeferredBlock<BlockLoot> crate(String name, int rarity) {
        return BLOCKS.registerBlock(name, p -> new BlockLoot(rarity, BlockLoot.CRATE, p),
                p -> p.mapColor(MapColor.WOOD).strength(0.15F, 0.0F).sound(SoundType.WOOD).noOcclusion());
    }

    private static DeferredBlock<BlockLoot> urn(String name, int rarity) {
        return BLOCKS.registerBlock(name, p -> new BlockLoot(rarity, BlockLoot.URN, p),
                p -> p.mapColor(MapColor.STONE).strength(0.15F, 0.0F).sound(ModSounds.URN_TYPE).noOcclusion());
    }
    public static final DeferredBlock<Block> METAL_BRASS = BLOCKS.registerSimpleBlock("metal_brass", ModBlocks::metal);
    public static final DeferredBlock<Block> METAL_THAUMIUM = BLOCKS.registerSimpleBlock("metal_thaumium", ModBlocks::metal);
    public static final DeferredBlock<Block> METAL_VOID = BLOCKS.registerSimpleBlock("metal_void", ModBlocks::metal);
    public static final DeferredBlock<Block> METAL_ALCHEMICAL = BLOCKS.registerSimpleBlock("metal_alchemical", ModBlocks::metal);
    public static final DeferredBlock<Block> METAL_ALCHEMICAL_ADVANCED = BLOCKS.registerSimpleBlock("metal_alchemical_advanced", ModBlocks::metal);
    // ---- paving stones / infusion pillars (BlockPavingStone, BlockPillar: Material.ROCK, hardness 2.5) ----
    public static final DeferredBlock<BlockPavingStone> PAVING_STONE_TRAVEL = BLOCKS.registerBlock("paving_stone_travel",
            p -> new BlockPavingStone(true, p), p -> rock(p).strength(2.5F).sound(SoundType.STONE));
    public static final DeferredBlock<BlockPavingStoneBarrier> PAVING_STONE_BARRIER = BLOCKS.registerBlock("paving_stone_barrier",
            BlockPavingStoneBarrier::new, p -> rock(p).strength(2.5F).sound(SoundType.STONE));
    public static final DeferredBlock<BlockPillar> PILLAR_ARCANE = BLOCKS.registerBlock("pillar_arcane",
            BlockPillar::new, p -> stone(p).strength(2.5F).noOcclusion());
    public static final DeferredBlock<BlockPillar> PILLAR_ANCIENT = BLOCKS.registerBlock("pillar_ancient",
            BlockPillar::new, p -> stone(p).strength(2.5F).noOcclusion());
    public static final DeferredBlock<BlockPillar> PILLAR_ELDRITCH = BLOCKS.registerBlock("pillar_eldritch",
            BlockPillar::new, p -> stone(p).strength(2.5F).noOcclusion());
    /** 1.12 BlockTranslucent "empty": a solid block with nothing but its edges. */
    public static final DeferredBlock<TransparentBlock> EMPTY = BLOCKS.registerBlock("empty", TransparentBlock::new,
            p -> p.strength(0.5F, 1.2F).sound(SoundType.STONE).noOcclusion());
    /** Invisible mob-only wall kept above barrier paving stones. Has no item. */
    public static final DeferredBlock<BlockBarrier> BARRIER = BLOCKS.registerBlock("barrier", BlockBarrier::new,
            p -> p.mapColor(MapColor.NONE).replaceable().noLootTable().noOcclusion().pushReaction(PushReaction.DESTROY)
                    .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));

    // ---- infusion matrix stabilisers ----
    public static final DeferredBlock<Block> MATRIX_SPEED = BLOCKS.registerSimpleBlock("matrix_speed", ModBlocks::stone);
    public static final DeferredBlock<Block> MATRIX_COST = BLOCKS.registerSimpleBlock("matrix_cost", ModBlocks::stone);

    // ---- devices ----
    /** 1.12 BlockTCDevice: Material.WOOD, hardness 2, resistance 20. Made from a crafting table with Salis Mundus. */
    public static final DeferredBlock<BlockArcaneWorkbench> ARCANE_WORKBENCH = BLOCKS.registerBlock("arcane_workbench", BlockArcaneWorkbench::new,
            p -> planks(p).strength(2.0F, 12.0F).noOcclusion());
    /** 1.12 BlockTable: hardness 2 and 2.5, any tool. */
    public static final DeferredBlock<BlockTable> TABLE_WOOD = BLOCKS.registerBlock("table_wood", BlockTable::new,
            p -> planks(p).strength(2.0F).noOcclusion());
    public static final DeferredBlock<BlockTable> TABLE_STONE = BLOCKS.registerBlock("table_stone", BlockTable::new,
            p -> rock(p).strength(2.5F).sound(SoundType.STONE).noOcclusion());

    /** 1.12 BlockTCDevice: Material.WOOD, hardness 2, resistance 20. Made from a wooden table with scribing tools. */
    public static final DeferredBlock<BlockResearchTable> RESEARCH_TABLE = BLOCKS.registerBlock("research_table",
            BlockResearchTable::new, p -> planks(p).strength(2.0F, 12.0F).noOcclusion());

    public static final DeferredBlock<BlockFocalManipulator> WAND_WORKBENCH =
            BLOCKS.registerBlock("wand_workbench", BlockFocalManipulator::new, ModBlocks::stoneDevice);

    /** 1.12: Material.WOOD, hardness 1.25, resistance 10. */
    public static final DeferredBlock<BlockArcaneWorkbenchCharger> ARCANE_WORKBENCH_CHARGER = BLOCKS.registerBlock("arcane_workbench_charger",
            BlockArcaneWorkbenchCharger::new, p -> planks(p).strength(1.25F, 6.0F).noOcclusion());
    /** 1.12 BlockCrucible (BlockTCDevice): Material.IRON, hardness 2, resistance 20. Made from a cauldron with Salis Mundus. */
    public static final DeferredBlock<BlockCrucible> CRUCIBLE = BLOCKS.registerBlock("crucible", BlockCrucible::new,
            p -> p.mapColor(MapColor.METAL).strength(2.0F, 12.0F).sound(SoundType.METAL).noOcclusion());

    // ---- infusion ----
    /** 1.12 BlockTCTile: Material.ROCK, hardness 2, resistance 20, drops without a pickaxe too. */
    private static Properties device(Properties p) {
        return rock(p).strength(2.0F, 12.0F).sound(SoundType.STONE).noOcclusion();
    }

    public static final DeferredBlock<BlockInfusionMatrix> INFUSION_MATRIX = BLOCKS.registerBlock("infusion_matrix",
            BlockInfusionMatrix::new, ModBlocks::device);
    public static final DeferredBlock<BlockPedestal> PEDESTAL_ARCANE = BLOCKS.registerBlock("pedestal_arcane",
            p -> new BlockPedestal(0.0F, p), ModBlocks::device);
    public static final DeferredBlock<BlockPedestal> PEDESTAL_ANCIENT = BLOCKS.registerBlock("pedestal_ancient",
            p -> new BlockPedestal(0.0F, p), ModBlocks::device);
    public static final DeferredBlock<BlockPedestal> PEDESTAL_ELDRITCH = BLOCKS.registerBlock("pedestal_eldritch",
            p -> new BlockPedestal(0.1F, p), ModBlocks::device);
    /** 1.12 BlockCandle: Material.CIRCUITS, hardness 0.1, light 0.9375. */
    public static final Map<DyeColor, DeferredBlock<BlockCandle>> CANDLES = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor dye : DyeColor.values()) {
            CANDLES.put(dye, BLOCKS.registerBlock("candle_" + dye.getName(), p -> new BlockCandle(dye, p),
                    p -> p.mapColor(dye).strength(0.1F).sound(SoundType.WOOL).lightLevel(s -> 14).noCollision().noOcclusion()
                            .pushReaction(PushReaction.DESTROY)));
        }
    }

    /** 1.12 BlockBannerTC: Material.WOOD, hardness 1. */
    public static final Map<DyeColor, DeferredBlock<BlockBannerTC>> BANNERS = new EnumMap<>(DyeColor.class);
    public static final DeferredBlock<BlockBannerTC> BANNER_CRIMSON_CULT = banner("crimson_cult", null);

    static {
        for (DyeColor dye : DyeColor.values()) {
            BANNERS.put(dye, banner(dye.getName(), dye));
        }
    }

    private static DeferredBlock<BlockBannerTC> banner(String name, @Nullable DyeColor dye) {
        return BLOCKS.registerBlock("banner_" + name, p -> new BlockBannerTC(dye, p),
                p -> p.mapColor(dye == null ? DyeColor.RED : dye).strength(1.0F).sound(SoundType.WOOD).noCollision().noOcclusion().ignitedByLava());
    }

    // ---- essentia ----
    /** 1.12 BlockNitor: Material.CIRCUITS, hardness 0.1, full light. */
    public static final Map<DyeColor, DeferredBlock<BlockNitor>> NITOR = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor dye : DyeColor.values()) {
            NITOR.put(dye, BLOCKS.registerBlock("nitor_" + dye.getName(), p -> new BlockNitor(dye, p),
                    p -> p.mapColor(dye).strength(0.1F).sound(SoundType.WOOL).lightLevel(s -> 15).noCollision().noOcclusion()
                            .pushReaction(PushReaction.DESTROY)));
        }
    }

    /** 1.12: basic loses 20 % of the essentia as flux, thaumium 10 %, void metal 5 %. */
    /** 1.12 BlockLamp: Material.IRON, hardness 1, resistance 20. */
    private static DeferredBlock<BlockLamp> lamp(String name, BiFunction<BlockPos, BlockState, TileLamp> tile) {
        return BLOCKS.registerBlock(name, p -> new BlockLamp(tile, p), p -> p.mapColor(MapColor.METAL).strength(1.0F, 12.0F)
                .sound(SoundType.METAL).lightLevel(s -> s.getValue(BlockLamp.ENABLED) ? 15 : 0).noOcclusion());
    }

    public static final DeferredBlock<BlockLamp> LAMP_ARCANE = lamp("lamp_arcane", TileLampArcane::new);
    public static final DeferredBlock<BlockLamp> LAMP_FERTILITY = lamp("lamp_fertility", TileLampFertility::new);
    public static final DeferredBlock<BlockLamp> LAMP_GROWTH = lamp("lamp_growth", TileLampGrowth::new);
    public static final DeferredBlock<BlockLevitator> LEVITATOR = BLOCKS.registerBlock("levitator",
            BlockLevitator::new, p -> planks(p).strength(2.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockCentrifuge> CENTRIFUGE = BLOCKS.registerBlock("centrifuge",
            BlockCentrifuge::new, p -> planks(p).strength(2.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockBellows> BELLOWS = BLOCKS.registerBlock("bellows",
            BlockBellows::new, p -> planks(p).strength(1.0F, 12.0F).noOcclusion());

    public static final DeferredBlock<BlockSmelter> SMELTER_BASIC = smelter("smelter_basic", 0.8F, 15);
    public static final DeferredBlock<BlockSmelter> SMELTER_THAUMIUM = smelter("smelter_thaumium", 0.9F, 10);
    public static final DeferredBlock<BlockSmelter> SMELTER_VOID = smelter("smelter_void", 0.95F, 15);

    private static DeferredBlock<BlockSmelter> smelter(String name, float efficiency, int speed) {
        return BLOCKS.registerBlock(name, p -> new BlockSmelter(efficiency, speed, p),
                p -> p.mapColor(MapColor.METAL).strength(2.0F, 12.0F).sound(SoundType.METAL)
                        .lightLevel(s -> s.getValue(BlockSmelter.ENABLED) ? 13 : 0));
    }

    public static final DeferredBlock<BlockSmelterAttachment> SMELTER_AUX = BLOCKS.registerBlock("smelter_aux",
            p -> new BlockSmelterAttachment(Block.box(3, 2, 0, 13, 14, 14), p), ModBlocks::machine);
    public static final DeferredBlock<BlockSmelterAttachment> SMELTER_VENT = BLOCKS.registerBlock("smelter_vent",
            p -> new BlockSmelterAttachment(Block.box(2, 2, 0, 14, 14, 8), p), ModBlocks::machine);

    public static final DeferredBlock<BlockAlembic> ALEMBIC = BLOCKS.registerBlock("alembic",
            BlockAlembic::new, p -> planks(p).strength(2.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockTube> TUBE = tube("tube", TileTube::new);
    public static final DeferredBlock<BlockTube> TUBE_VALVE = tube("tube_valve", TileTubeValve::new);
    public static final DeferredBlock<BlockTube> TUBE_RESTRICT = tube("tube_restrict", TileTubeRestrict::new);
    public static final DeferredBlock<BlockTube> TUBE_ONEWAY = tube("tube_oneway", TileTubeOneway::new);
    public static final DeferredBlock<BlockTube> TUBE_FILTER = tube("tube_filter", TileTubeFilter::new);
    public static final DeferredBlock<BlockTube> TUBE_BUFFER = tube("tube_buffer", TileTubeBuffer::new);

    public static final DeferredBlock<BlockRechargePedestal> RECHARGE_PEDESTAL = BLOCKS.registerBlock("recharge_pedestal",
            BlockRechargePedestal::new, ModBlocks::device);

    private static DeferredBlock<BlockTube> tube(String name, BiFunction<BlockPos, BlockState, TileTube> tile) {
        return BLOCKS.registerBlock(name, p -> new BlockTube(tile, p), p -> machine(p).strength(0.5F, 3.0F));
    }

    /** 1.12: Material.IRON, hardness 1, resistance 10, drops without a pickaxe too. */
    private static Properties machine(Properties p) {
        return p.mapColor(MapColor.METAL).strength(1.0F, 6.0F).sound(SoundType.METAL).noOcclusion();
    }

    public static final DeferredBlock<BlockJar> JAR_NORMAL = BLOCKS.registerBlock("jar_normal", BlockJar::new, ModBlocks::jar);
    public static final DeferredBlock<BlockJar> JAR_VOID = BLOCKS.registerBlock("jar_void", BlockJar::new, ModBlocks::jar);

    public static final DeferredBlock<BlockJarBrain> JAR_BRAIN = BLOCKS.registerBlock("jar_brain", BlockJarBrain::new, ModBlocks::jar);
    /** 1.12 BlockTCDevice: Material.IRON, hardness 2, resistance 20. Made from alchemical metal with Salis Mundus. */
    public static final DeferredBlock<BlockThaumatorium> THAUMATORIUM = BLOCKS.registerBlock("thaumatorium",
            p -> new BlockThaumatorium(false, p), ModBlocks::metalDevice);
    public static final DeferredBlock<BlockThaumatorium> THAUMATORIUM_TOP = BLOCKS.registerBlock("thaumatorium_top",
            p -> new BlockThaumatorium(true, p), ModBlocks::metalDevice);
    public static final DeferredBlock<BlockBrainBox> BRAIN_BOX = BLOCKS.registerBlock("brain_box", BlockBrainBox::new, ModBlocks::machine);
    public static final DeferredBlock<BlockMirror> MIRROR = BLOCKS.registerBlock("mirror",
            p -> new BlockMirror(TileMirror::new, p), ModBlocks::mirror);
    public static final DeferredBlock<BlockMirror> MIRROR_ESSENTIA = BLOCKS.registerBlock("mirror_essentia",
            p -> new BlockMirror(TileMirrorEssentia::new, p), ModBlocks::mirror);
    public static final DeferredBlock<BlockEssentiaTransport> ESSENTIA_INPUT = BLOCKS.registerBlock("essentia_input",
            p -> new BlockEssentiaTransport(TileEssentiaTransfuser.Input::new, p), ModBlocks::machine);
    public static final DeferredBlock<BlockEssentiaTransport> ESSENTIA_OUTPUT = BLOCKS.registerBlock("essentia_output",
            p -> new BlockEssentiaTransport(TileEssentiaTransfuser.Output::new, p), ModBlocks::machine);

    public static final DeferredBlock<BlockVoidSiphon> VOID_SIPHON = BLOCKS.registerBlock("void_siphon", BlockVoidSiphon::new, ModBlocks::metalDevice);

    /** 1.12 BlockInlay: Material.IRON, hardness 0.5, resistance 7.5, light 1. */
    public static final DeferredBlock<BlockInlay> INLAY = BLOCKS.registerBlock("inlay", BlockInlay::new,
            p -> metal(p).strength(0.5F, 1.5F).lightLevel(s -> 1).noCollision());
    public static final DeferredBlock<BlockStabilizer> STABILIZER = BLOCKS.registerBlock("stabilizer", BlockStabilizer::new,
            p -> device(p).lightLevel(s -> 4));
    /** 1.12 BlockVisBattery: Material.ROCK, hardness 0.5, shines with its charge. */
    public static final DeferredBlock<BlockVisBattery> VIS_BATTERY = BLOCKS.registerBlock("vis_battery", BlockVisBattery::new,
            p -> rock(p).requiresCorrectToolForDrops().strength(0.5F).sound(SoundType.STONE).randomTicks().lightLevel(s -> s.getValue(BlockVisBattery.CHARGE)));
    public static final DeferredBlock<BlockVisGenerator> VIS_GENERATOR = BLOCKS.registerBlock("vis_generator", BlockVisGenerator::new,
            p -> planks(p).strength(2.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockCondenser> CONDENSER = BLOCKS.registerBlock("condenser", BlockCondenser::new, ModBlocks::metalDevice);
    /** 1.12 BlockCondenserLattice: Material.IRON, hardness 0.5, resistance 15, light 0.33 unless it is clogged. */
    public static final DeferredBlock<BlockCondenserLattice> CONDENSER_LATTICE = BLOCKS.registerBlock("condenser_lattice", BlockCondenserLattice::new,
            p -> metal(p).strength(0.5F, 3.0F).lightLevel(s -> 4).noOcclusion());
    public static final DeferredBlock<BlockCondenserLattice> CONDENSER_LATTICE_DIRTY = BLOCKS.registerBlock("condenser_lattice_dirty",
            BlockCondenserLattice::new, p -> metal(p).strength(0.5F, 3.0F).noOcclusion());

    public static final DeferredBlock<BlockHungryChest> HUNGRY_CHEST = BLOCKS.registerBlock("hungry_chest", BlockHungryChest::new,
            p -> planks(p).strength(2.5F).noOcclusion());
    /** 1.12 BlockInfernalFurnace: light 0.9. Made with Salis Mundus, turns back into lava. */
    public static final DeferredBlock<BlockInfernalFurnace> INFERNAL_FURNACE = BLOCKS.registerBlock("infernal_furnace", BlockInfernalFurnace::new,
            p -> stoneDevice(p).lightLevel(s -> 13).noLootTable());
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_BRICK = BLOCKS.registerBlock("placeholder_brick", BlockPlaceholder::new, ModBlocks::placeholder);
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_OBSIDIAN = BLOCKS.registerBlock("placeholder_obsidian", BlockPlaceholder::new,
            ModBlocks::placeholder);
    /** 1.12 BlockGolemBuilder: a piston again when it is broken; around it are the parts of the golem press. */
    public static final DeferredBlock<BlockGolemBuilder> GOLEM_BUILDER = BLOCKS.registerBlock("golem_builder", BlockGolemBuilder::new,
            ModBlocks::stoneDevice);
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_BARS = BLOCKS.registerBlock("placeholder_bars", BlockPlaceholder::new,
            ModBlocks::placeholder);
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_ANVIL = BLOCKS.registerBlock("placeholder_anvil", BlockPlaceholder::new,
            ModBlocks::placeholder);
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_CAULDRON = BLOCKS.registerBlock("placeholder_cauldron", BlockPlaceholder::new,
            p -> placeholder(p).lightLevel(s -> 13));
    public static final DeferredBlock<BlockPlaceholder> PLACEHOLDER_TABLE = BLOCKS.registerBlock("placeholder_table", BlockPlaceholder::new,
            ModBlocks::placeholder);
    /** 1.12 BlockRedstoneRelay: Material.CIRCUITS, breaks at once. */
    public static final DeferredBlock<BlockRedstoneRelay> REDSTONE_RELAY = BLOCKS.registerBlock("redstone_relay", BlockRedstoneRelay::new,
            p -> p.instabreak().sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY));
    /** 1.12 activatorRail, a BlockRailPowered. */
    public static final DeferredBlock<BlockArcaneRail> ACTIVATOR_RAIL = BLOCKS.registerBlock("activator_rail", BlockArcaneRail::new,
            p -> p.noCollision().strength(0.7F));
    /** 1.12 BlockArcaneEar: Material.WOOD, hardness 1, resistance 20. */
    public static final DeferredBlock<BlockArcaneEar> ARCANE_EAR = BLOCKS.registerBlock("arcane_ear", p -> new BlockArcaneEar(false, p),
            p -> planks(p).strength(1.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockArcaneEar> ARCANE_EAR_TOGGLE = BLOCKS.registerBlock("arcane_ear_toggle", p -> new BlockArcaneEar(true, p),
            p -> planks(p).strength(1.0F, 12.0F).noOcclusion());
    public static final DeferredBlock<BlockDioptra> DIOPTRA = BLOCKS.registerBlock("dioptra", BlockDioptra::new, ModBlocks::stoneDevice);
    public static final DeferredBlock<BlockPatternCrafter> PATTERN_CRAFTER = BLOCKS.registerBlock("pattern_crafter", BlockPatternCrafter::new,
            ModBlocks::metalDevice);
    public static final DeferredBlock<BlockWaterJug> EVERFULL_URN = BLOCKS.registerBlock("everfull_urn", BlockWaterJug::new, ModBlocks::stoneDevice);

    public static final DeferredBlock<BlockSpa> SPA = BLOCKS.registerBlock("spa", BlockSpa::new,
            p -> rock(p).requiresCorrectToolForDrops().strength(2.0F, 12.0F).sound(SoundType.STONE));
    public static final DeferredBlock<BlockPotionSprayer> POTION_SPRAYER = BLOCKS.registerBlock("potion_sprayer", BlockPotionSprayer::new,
            p -> p.mapColor(MapColor.METAL).strength(2.0F, 12.0F).sound(SoundType.METAL));
    public static final DeferredBlock<BlockFluidPure> PURIFYING_FLUID = BLOCKS.registerBlock("purifying_fluid", BlockFluidPure::new,
            p -> fluid(p).mapColor(MapColor.COLOR_LIGHT_GRAY).lightLevel(s -> s.getFluidState().getAmount() * 5 / 8));
    public static final DeferredBlock<BlockFluidDeath> LIQUID_DEATH = BLOCKS.registerBlock("liquid_death", BlockFluidDeath::new,
            p -> fluid(p).mapColor(MapColor.COLOR_PURPLE));
    // ---- taint ----
    /** 1.12 BlockTaint: hardness 10, resistance 100. */
    private static DeferredBlock<BlockTaint> taint(String name) {
        return BLOCKS.registerBlock(name, BlockTaint::new, p -> taint(p).strength(10.0F, 60.0F));
    }

    /** ThaumcraftMaterials.MATERIAL_TAINT: water can not wash it away, pistons break it. */
    private static Properties taint(Properties p) {
        return p.mapColor(MapColor.COLOR_PURPLE).sound(ModSounds.GORE_TYPE).pushReaction(PushReaction.DESTROY).randomTicks();
    }

    public static final DeferredBlock<BlockTaintFibre> TAINT_FIBRE = BLOCKS.registerBlock("taint_fibre", BlockTaintFibre::new,
            p -> taint(p).strength(1.0F).noOcclusion().forceSolidOn().replaceable().noLootTable().lightLevel(
                    s -> s.getValue(BlockTaintFibre.GROWTH) == 3 ? 12 : s.getValue(BlockTaintFibre.GROWTH) % 2 == 0 && s.getValue(BlockTaintFibre.GROWTH) > 0 ? 6 : 0));
    public static final DeferredBlock<BlockTaint> TAINT_CRUST = taint("taint_crust");
    public static final DeferredBlock<BlockTaint> TAINT_SOIL = taint("taint_soil");
    public static final DeferredBlock<BlockTaint> TAINT_ROCK = taint("taint_rock");
    public static final DeferredBlock<BlockTaint> TAINT_GEYSER = taint("taint_geyser");
    public static final DeferredBlock<BlockTaintFeature> TAINT_FEATURE = BLOCKS.registerBlock("taint_feature", BlockTaintFeature::new,
            p -> taint(p).strength(0.1F).noOcclusion().forceSolidOn().lightLevel(s -> 9));
    public static final DeferredBlock<BlockTaintLog> TAINT_LOG = BLOCKS.registerBlock("taint_log", BlockTaintLog::new,
            p -> taint(p).strength(3.0F, 60.0F));
    public static final DeferredBlock<BlockFluxGoo> FLUX_GOO = BLOCKS.registerBlock("flux_goo", BlockFluxGoo::new,
            p -> taint(p).noCollision().forceSolidOn().strength(0.0F).noLootTable());
    /** 1.12 BlockFlesh: Material.SPONGE, hardness 0.25, resistance 2. */
    public static final DeferredBlock<Block> FLESH_BLOCK = BLOCKS.registerSimpleBlock("flesh_block",
            p -> p.mapColor(MapColor.WOOL).strength(0.25F, 1.2F).sound(ModSounds.GORE_TYPE));

    private static Properties fluid(Properties p) {
        return p.replaceable().noCollision().strength(0.0F).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY);
    }

    /** 1.12 BlockTCDevice of Material.ROCK: hardness 2, resistance 20. */
    private static Properties stoneDevice(Properties p) {
        return rock(p).requiresCorrectToolForDrops().strength(2.0F, 12.0F).sound(SoundType.STONE).noOcclusion();
    }

    /** 1.12 BlockPlaceholder: Material.ROCK, hardness 2.5, unmovable. */
    private static Properties placeholder(Properties p) {
        return rock(p).requiresCorrectToolForDrops().strength(2.5F).sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    private static Properties metalDevice(Properties p) {
        return p.mapColor(MapColor.METAL).strength(2.0F, 12.0F).sound(SoundType.METAL).noOcclusion();
    }

    private static Properties mirror(Properties p) {
        return p.mapColor(MapColor.METAL).strength(0.1F, 12.0F).sound(ModSounds.JAR_TYPE).noOcclusion();
    }

    private static Properties jar(Properties p) {
        return p.mapColor(MapColor.NONE).strength(0.3F, 12.0F).sound(ModSounds.JAR_TYPE).noOcclusion();
    }

    /** 1.12 BlockEffect: Material.AIR, resistance 999, full light. */
    public static final DeferredBlock<BlockGlimmer> EFFECT_GLIMMER = BLOCKS.registerBlock("effect_glimmer", BlockGlimmer::new,
            p -> p.replaceable().noCollision().noOcclusion().noLootTable().strength(1.0F, 999.0F).lightLevel(s -> 15).pushReaction(PushReaction.DESTROY));

    /** 1.12 BlockEffect "effect_shock" and "effect_sap": gone with their first random tick. */
    public static final DeferredBlock<BlockEffect> EFFECT_SHOCK = BLOCKS.registerBlock("effect_shock", BlockEffect::new, ModBlocks::effect);
    public static final DeferredBlock<BlockEffect> EFFECT_SAP = BLOCKS.registerBlock("effect_sap", BlockEffect::new, ModBlocks::effect);

    private static Properties effect(Properties p) {
        return p.replaceable().noCollision().noOcclusion().noLootTable().strength(1.0F, 999.0F).lightLevel(s -> 7).randomTicks()
                .pushReaction(PushReaction.DESTROY);
    }

    /** 1.12 BlockHole: Material.ROCK, unbreakable, light 0.7. Made by the rift focus. */
    public static final DeferredBlock<BlockHole> HOLE = BLOCKS.registerBlock("hole", BlockHole::new,
            p -> rock(p).strength(-1.0F, 3600000.0F).sound(SoundType.WOOL).lightLevel(s -> 10).noCollision().noOcclusion().noLootTable());

    /** Blocks that get no BlockItem (1.12 registered them without a creative-tab item). */
    public static boolean hasItem(DeferredHolder<Block, ? extends Block> block) {
        return block != BARRIER && block != HOLE && block != PURIFYING_FLUID && block != LIQUID_DEATH && block != FLUX_GOO;
    }

    private ModBlocks() {}
}
