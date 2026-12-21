package thaumcraft.init;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.common.tiles.misc.TileBarrierStone;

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

    private ModBlockEntities() {}
}
