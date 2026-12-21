package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.IDustTrigger;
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

    // TODO(triggers): bookshelf -> Thaumonomicon and the multiblocks
    //  (infernal furnace, infusion altars, thaumatorium, golem press) once those are ported.

    private ModDustTriggers() {}

    public static void init() {
        IDustTrigger.registerDustTrigger(new DustTriggerSimple("FIRSTSTEPS@1", MAKES_ARCANE_WORKBENCH, ModBlocks.ARCANE_WORKBENCH));
        IDustTrigger.registerDustTrigger(new DustTriggerSimple("UNLOCKALCHEMY@1", MAKES_CRUCIBLE, ModBlocks.CRUCIBLE));
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path));
    }
}
