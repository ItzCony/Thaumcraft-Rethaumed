package thaumcraft.client;

import java.util.List;

import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import thaumcraft.Thaumcraft;
import thaumcraft.client.color.AspectItemTint;
import thaumcraft.client.gui.GuiArcaneWorkbench;
import thaumcraft.client.renderers.tile.TileCrucibleRenderer;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModMenus;

/** Client entry point. Port of 1.12.2 ClientProxy / ColorHandler. */
@Mod(value = Thaumcraft.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public class ThaumcraftClient {
    public ThaumcraftClient(ModContainer container) {
    }

    /** 1.12 ColorHandler itemEssentiaColourHandler -> item model tint "thaumcraft:aspect". */
    @SubscribeEvent
    static void registerItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspect"), AspectItemTint.MAP_CODEC);
    }

    /** 1.12 ColorHandler: greatwood leaves use biome foliage colour, silverwood leaves stay white (untinted). */
    @SubscribeEvent
    static void registerBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.foliage()), ModBlocks.LEAVES_GREATWOOD.get());
        // 1.12 CrystalModel: tint index 0 = aspect colour
        for (var crystal : List.of(ModBlocks.CRYSTAL_AER, ModBlocks.CRYSTAL_IGNIS, ModBlocks.CRYSTAL_AQUA, ModBlocks.CRYSTAL_TERRA,
                ModBlocks.CRYSTAL_ORDO, ModBlocks.CRYSTAL_PERDITIO, ModBlocks.CRYSTAL_VITIUM)) {
            event.register(List.of(BlockTintSources.constant(0xFF000000 | crystal.get().getColor())), crystal.get());
        }
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CRUCIBLE.get(), TileCrucibleRenderer::new);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ARCANE_WORKBENCH.get(), GuiArcaneWorkbench::new);
    }
}
