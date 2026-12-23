package thaumcraft.init;

import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;
import thaumcraft.common.tiles.crafting.TilePatternCrafter;
import thaumcraft.common.tiles.crafting.TilePedestal;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.common.tiles.crafting.TileThaumatoriumTop;
import thaumcraft.common.tiles.crafting.TileVoidSiphon;
import thaumcraft.common.tiles.devices.TileArcaneEar;
import thaumcraft.common.tiles.devices.TileBellows;
import thaumcraft.common.tiles.devices.TileCondenser;
import thaumcraft.common.tiles.devices.TileDioptra;
import thaumcraft.common.tiles.devices.TileHungryChest;
import thaumcraft.common.tiles.devices.TileInfernalFurnace;
import thaumcraft.common.tiles.devices.TileJarBrain;
import thaumcraft.common.tiles.devices.TileLampArcane;
import thaumcraft.common.tiles.devices.TileLampFertility;
import thaumcraft.common.tiles.devices.TileLampGrowth;
import thaumcraft.common.tiles.devices.TileLevitator;
import thaumcraft.common.tiles.devices.TileMirror;
import thaumcraft.common.tiles.devices.TileMirrorEssentia;
import thaumcraft.common.tiles.devices.TilePotionSprayer;
import thaumcraft.common.tiles.devices.TileRechargePedestal;
import thaumcraft.common.tiles.devices.TileRedstoneRelay;
import thaumcraft.common.tiles.devices.TileSpa;
import thaumcraft.common.tiles.devices.TileStabilizer;
import thaumcraft.common.tiles.devices.TileVisGenerator;
import thaumcraft.common.tiles.devices.TileWaterJug;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.common.tiles.essentia.TileCentrifuge;
import thaumcraft.common.tiles.essentia.TileEssentiaTransfuser;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.common.tiles.essentia.TileSmelter;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;
import thaumcraft.common.tiles.essentia.TileTubeFilter;
import thaumcraft.common.tiles.essentia.TileTubeOneway;
import thaumcraft.common.tiles.essentia.TileTubeRestrict;
import thaumcraft.common.tiles.essentia.TileTubeValve;
import thaumcraft.common.tiles.misc.TileBanner;
import thaumcraft.common.tiles.misc.TileBarrierStone;
import thaumcraft.common.tiles.misc.TileHole;
import thaumcraft.common.tiles.misc.TileNitor;

/** Port of the 1.12.2 tile entity registrations (GameRegistry.registerTileEntity). */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Thaumcraft.MODID);

    public static final Supplier<BlockEntityType<TileBarrierStone>> BARRIER_STONE = BLOCK_ENTITY_TYPES.register(
            "barrier_stone", () -> new BlockEntityType<>(TileBarrierStone::new, ModBlocks.PAVING_STONE_BARRIER.get()));

    public static final Supplier<BlockEntityType<TileCrucible>> CRUCIBLE = BLOCK_ENTITY_TYPES.register(
            "crucible", () -> new BlockEntityType<>(TileCrucible::new, ModBlocks.CRUCIBLE.get()));

    public static final Supplier<BlockEntityType<TileArcaneWorkbench>> ARCANE_WORKBENCH = BLOCK_ENTITY_TYPES.register(
            "arcane_workbench", () -> new BlockEntityType<>(TileArcaneWorkbench::new, ModBlocks.ARCANE_WORKBENCH.get()));

    public static final Supplier<BlockEntityType<TileHole>> HOLE = BLOCK_ENTITY_TYPES.register("hole",
            () -> new BlockEntityType<>(TileHole::new, ModBlocks.HOLE.get()));
    public static final Supplier<BlockEntityType<TileBanner>> BANNER = BLOCK_ENTITY_TYPES.register("banner",
            () -> new BlockEntityType<>(TileBanner::new, Stream.concat(ModBlocks.BANNERS.values().stream(), Stream.of(ModBlocks.BANNER_CRIMSON_CULT))
                    .map(DeferredBlock::get).toArray(Block[]::new)));
    public static final Supplier<BlockEntityType<TileNitor>> NITOR = BLOCK_ENTITY_TYPES.register("nitor",
            () -> new BlockEntityType<>(TileNitor::new, ModBlocks.NITOR.values().stream().map(b -> (Block) b.get()).toArray(Block[]::new)));
    public static final Supplier<BlockEntityType<TileSmelter>> SMELTER = BLOCK_ENTITY_TYPES.register("smelter",
            () -> new BlockEntityType<>(TileSmelter::new, ModBlocks.SMELTER_BASIC.get(), ModBlocks.SMELTER_THAUMIUM.get(), ModBlocks.SMELTER_VOID.get()));
    public static final Supplier<BlockEntityType<TileAlembic>> ALEMBIC = BLOCK_ENTITY_TYPES.register("alembic",
            () -> new BlockEntityType<>(TileAlembic::new, ModBlocks.ALEMBIC.get()));
    public static final Supplier<BlockEntityType<TileJarFillable>> JAR = BLOCK_ENTITY_TYPES.register("jar",
            () -> new BlockEntityType<>(TileJarFillable::new, ModBlocks.JAR_NORMAL.get(), ModBlocks.JAR_VOID.get()));

    public static final Supplier<BlockEntityType<TileInfusionMatrix>> INFUSION_MATRIX = BLOCK_ENTITY_TYPES.register("infusion_matrix",
            () -> new BlockEntityType<>(TileInfusionMatrix::new, ModBlocks.INFUSION_MATRIX.get()));

    public static final Supplier<BlockEntityType<TilePedestal>> PEDESTAL = BLOCK_ENTITY_TYPES.register("pedestal",
            () -> new BlockEntityType<>(TilePedestal::new, ModBlocks.PEDESTAL_ARCANE.get(), ModBlocks.PEDESTAL_ANCIENT.get(),
                    ModBlocks.PEDESTAL_ELDRITCH.get()));

    public static final Supplier<BlockEntityType<TileFocalManipulator>> WAND_WORKBENCH = BLOCK_ENTITY_TYPES.register("wand_workbench",
            () -> new BlockEntityType<>(TileFocalManipulator::new, ModBlocks.WAND_WORKBENCH.get()));
    public static final Supplier<BlockEntityType<TileResearchTable>> RESEARCH_TABLE = BLOCK_ENTITY_TYPES.register("research_table",
            () -> new BlockEntityType<>(TileResearchTable::new, ModBlocks.RESEARCH_TABLE.get()));

    public static final Supplier<BlockEntityType<TileCentrifuge>> CENTRIFUGE = BLOCK_ENTITY_TYPES.register("centrifuge",
            () -> new BlockEntityType<>(TileCentrifuge::new, ModBlocks.CENTRIFUGE.get()));
    public static final Supplier<BlockEntityType<TileBellows>> BELLOWS = BLOCK_ENTITY_TYPES.register("bellows",
            () -> new BlockEntityType<>(TileBellows::new, ModBlocks.BELLOWS.get()));
    public static final Supplier<BlockEntityType<TileTube>> TUBE = BLOCK_ENTITY_TYPES.register("tube",
            () -> new BlockEntityType<>(TileTube::new, ModBlocks.TUBE.get()));
    public static final Supplier<BlockEntityType<TileTubeValve>> TUBE_VALVE = BLOCK_ENTITY_TYPES.register("tube_valve",
            () -> new BlockEntityType<>(TileTubeValve::new, ModBlocks.TUBE_VALVE.get()));
    public static final Supplier<BlockEntityType<TileTubeRestrict>> TUBE_RESTRICT = BLOCK_ENTITY_TYPES.register("tube_restrict",
            () -> new BlockEntityType<>(TileTubeRestrict::new, ModBlocks.TUBE_RESTRICT.get()));
    public static final Supplier<BlockEntityType<TileTubeOneway>> TUBE_ONEWAY = BLOCK_ENTITY_TYPES.register("tube_oneway",
            () -> new BlockEntityType<>(TileTubeOneway::new, ModBlocks.TUBE_ONEWAY.get()));
    public static final Supplier<BlockEntityType<TileTubeFilter>> TUBE_FILTER = BLOCK_ENTITY_TYPES.register("tube_filter",
            () -> new BlockEntityType<>(TileTubeFilter::new, ModBlocks.TUBE_FILTER.get()));
    public static final Supplier<BlockEntityType<TileTubeBuffer>> TUBE_BUFFER = BLOCK_ENTITY_TYPES.register("tube_buffer",
            () -> new BlockEntityType<>(TileTubeBuffer::new, ModBlocks.TUBE_BUFFER.get()));
    public static final Supplier<BlockEntityType<TileJarBrain>> JAR_BRAIN = BLOCK_ENTITY_TYPES.register("jar_brain",
            () -> new BlockEntityType<>(TileJarBrain::new, ModBlocks.JAR_BRAIN.get()));
    public static final Supplier<BlockEntityType<TileEssentiaTransfuser.Input>> ESSENTIA_INPUT = BLOCK_ENTITY_TYPES.register("essentia_input",
            () -> new BlockEntityType<>(TileEssentiaTransfuser.Input::new, ModBlocks.ESSENTIA_INPUT.get()));
    public static final Supplier<BlockEntityType<TileEssentiaTransfuser.Output>> ESSENTIA_OUTPUT = BLOCK_ENTITY_TYPES.register("essentia_output",
            () -> new BlockEntityType<>(TileEssentiaTransfuser.Output::new, ModBlocks.ESSENTIA_OUTPUT.get()));

    public static final Supplier<BlockEntityType<TileThaumatorium>> THAUMATORIUM = BLOCK_ENTITY_TYPES.register("thaumatorium",
            () -> new BlockEntityType<>(TileThaumatorium::new, ModBlocks.THAUMATORIUM.get()));
    public static final Supplier<BlockEntityType<TileThaumatoriumTop>> THAUMATORIUM_TOP = BLOCK_ENTITY_TYPES.register("thaumatorium_top",
            () -> new BlockEntityType<>(TileThaumatoriumTop::new, ModBlocks.THAUMATORIUM_TOP.get()));
    public static final Supplier<BlockEntityType<TileMirror>> MIRROR = BLOCK_ENTITY_TYPES.register("mirror",
            () -> new BlockEntityType<>(TileMirror::new, ModBlocks.MIRROR.get()));
    public static final Supplier<BlockEntityType<TileMirrorEssentia>> MIRROR_ESSENTIA = BLOCK_ENTITY_TYPES.register("mirror_essentia",
            () -> new BlockEntityType<>(TileMirrorEssentia::new, ModBlocks.MIRROR_ESSENTIA.get()));

    public static final Supplier<BlockEntityType<TileLampArcane>> LAMP_ARCANE = BLOCK_ENTITY_TYPES.register("lamp_arcane",
            () -> new BlockEntityType<>(TileLampArcane::new, ModBlocks.LAMP_ARCANE.get()));
    public static final Supplier<BlockEntityType<TileLampFertility>> LAMP_FERTILITY = BLOCK_ENTITY_TYPES.register("lamp_fertility",
            () -> new BlockEntityType<>(TileLampFertility::new, ModBlocks.LAMP_FERTILITY.get()));
    public static final Supplier<BlockEntityType<TileLampGrowth>> LAMP_GROWTH = BLOCK_ENTITY_TYPES.register("lamp_growth",
            () -> new BlockEntityType<>(TileLampGrowth::new, ModBlocks.LAMP_GROWTH.get()));
    public static final Supplier<BlockEntityType<TileLevitator>> LEVITATOR = BLOCK_ENTITY_TYPES.register("levitator",
            () -> new BlockEntityType<>(TileLevitator::new, ModBlocks.LEVITATOR.get()));
    public static final Supplier<BlockEntityType<TileRechargePedestal>> RECHARGE_PEDESTAL = BLOCK_ENTITY_TYPES.register("recharge_pedestal",
            () -> new BlockEntityType<>(TileRechargePedestal::new, ModBlocks.RECHARGE_PEDESTAL.get()));

    public static final Supplier<BlockEntityType<TileVoidSiphon>> VOID_SIPHON = BLOCK_ENTITY_TYPES.register("void_siphon",
            () -> new BlockEntityType<>(TileVoidSiphon::new, ModBlocks.VOID_SIPHON.get()));

    public static final Supplier<BlockEntityType<TileStabilizer>> STABILIZER = BLOCK_ENTITY_TYPES.register("stabilizer",
            () -> new BlockEntityType<>(TileStabilizer::new, ModBlocks.STABILIZER.get()));
    public static final Supplier<BlockEntityType<TileVisGenerator>> VIS_GENERATOR = BLOCK_ENTITY_TYPES.register("vis_generator",
            () -> new BlockEntityType<>(TileVisGenerator::new, ModBlocks.VIS_GENERATOR.get()));
    public static final Supplier<BlockEntityType<TileCondenser>> CONDENSER = BLOCK_ENTITY_TYPES.register("condenser",
            () -> new BlockEntityType<>(TileCondenser::new, ModBlocks.CONDENSER.get()));
    public static final Supplier<BlockEntityType<TileHungryChest>> HUNGRY_CHEST = BLOCK_ENTITY_TYPES.register("hungry_chest",
            () -> new BlockEntityType<>(TileHungryChest::new, ModBlocks.HUNGRY_CHEST.get()));
    public static final Supplier<BlockEntityType<TileInfernalFurnace>> INFERNAL_FURNACE = BLOCK_ENTITY_TYPES.register("infernal_furnace",
            () -> new BlockEntityType<>(TileInfernalFurnace::new, ModBlocks.INFERNAL_FURNACE.get()));
    public static final Supplier<BlockEntityType<TileRedstoneRelay>> REDSTONE_RELAY = BLOCK_ENTITY_TYPES.register("redstone_relay",
            () -> new BlockEntityType<>(TileRedstoneRelay::new, ModBlocks.REDSTONE_RELAY.get()));
    public static final Supplier<BlockEntityType<TileArcaneEar>> ARCANE_EAR = BLOCK_ENTITY_TYPES.register("arcane_ear",
            () -> new BlockEntityType<>(TileArcaneEar::new, ModBlocks.ARCANE_EAR.get(), ModBlocks.ARCANE_EAR_TOGGLE.get()));
    public static final Supplier<BlockEntityType<TileDioptra>> DIOPTRA = BLOCK_ENTITY_TYPES.register("dioptra",
            () -> new BlockEntityType<>(TileDioptra::new, ModBlocks.DIOPTRA.get()));
    public static final Supplier<BlockEntityType<TilePatternCrafter>> PATTERN_CRAFTER = BLOCK_ENTITY_TYPES.register("pattern_crafter",
            () -> new BlockEntityType<>(TilePatternCrafter::new, ModBlocks.PATTERN_CRAFTER.get()));
    public static final Supplier<BlockEntityType<TileWaterJug>> EVERFULL_URN = BLOCK_ENTITY_TYPES.register("everfull_urn",
            () -> new BlockEntityType<>(TileWaterJug::new, ModBlocks.EVERFULL_URN.get()));
    public static final Supplier<BlockEntityType<TileSpa>> SPA = BLOCK_ENTITY_TYPES.register("spa",
            () -> new BlockEntityType<>(TileSpa::new, ModBlocks.SPA.get()));
    public static final Supplier<BlockEntityType<TileGolemBuilder>> GOLEM_BUILDER = BLOCK_ENTITY_TYPES.register("golem_builder",
            () -> new BlockEntityType<>(TileGolemBuilder::new, ModBlocks.GOLEM_BUILDER.get()));
    public static final Supplier<BlockEntityType<TilePotionSprayer>> POTION_SPRAYER = BLOCK_ENTITY_TYPES.register("potion_sprayer",
            () -> new BlockEntityType<>(TilePotionSprayer::new, ModBlocks.POTION_SPRAYER.get()));

    private ModBlockEntities() {}
}
