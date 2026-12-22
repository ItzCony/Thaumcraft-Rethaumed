package thaumcraft.init;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;
import thaumcraft.common.tiles.crafting.TilePedestal;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.common.tiles.essentia.TileSmelter;
import thaumcraft.common.tiles.misc.TileBarrierStone;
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

    public static final Supplier<BlockEntityType<TileResearchTable>> RESEARCH_TABLE = BLOCK_ENTITY_TYPES.register("research_table",
            () -> new BlockEntityType<>(TileResearchTable::new, ModBlocks.RESEARCH_TABLE.get()));

    private ModBlockEntities() {}
}
