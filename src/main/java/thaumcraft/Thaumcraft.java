package thaumcraft;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.minecraft.world.level.block.DispenserBlock;

import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModCreativeTabs;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModDustTriggers;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModFeatures;
import thaumcraft.init.ModGameTests;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModParticles;
import thaumcraft.init.ModRecipes;
import thaumcraft.init.ModSounds;
import thaumcraft.init.ModResearch;
import thaumcraft.api.research.ResearchEntry;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

@Mod(Thaumcraft.MODID)
public class Thaumcraft {
    public static final String MODID = "thaumcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Thaumcraft(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModRecipes.RECIPE_BOOK_CATEGORIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModMobEffects.MOB_EFFECTS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        modEventBus.addListener(FMLCommonSetupEvent.class,
                event -> event.enqueueWork(() -> DispenserBlock.registerProjectileBehavior(ModItems.ALUMENTUM)));
        modEventBus.addListener(RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SMELTER.get(), WorldlyContainerWrapper::new);
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.PEDESTAL.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                });
        ModDustTriggers.init();
        ModResearch.init();
        modEventBus.addListener(DataPackRegistryEvent.NewRegistry.class,
                event -> event.dataPackRegistry(ResearchEntry.REGISTRY, ResearchEntry.CODEC, ResearchEntry.CODEC));
        if (!FMLEnvironment.isProduction()) {
            ModGameTests.register(modEventBus);
        }
    }
}
