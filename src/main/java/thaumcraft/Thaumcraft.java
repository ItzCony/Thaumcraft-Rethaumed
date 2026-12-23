package thaumcraft;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.transfer.fluid.DispenseFluidContainer;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.slf4j.Logger;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.blocks.devices.BlockVisGenerator;
import thaumcraft.common.lib.SpawnAllowed;
import thaumcraft.common.world.OreCountPlacement;
import thaumcraft.common.world.RandomHeightPlacement;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModCreativeTabs;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModDustTriggers;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModFeatures;
import thaumcraft.init.ModFluids;
import thaumcraft.init.ModFoci;
import thaumcraft.init.ModGameTests;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModLoot;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModRecipes;
import thaumcraft.init.ModResearch;
import thaumcraft.init.ModSounds;

@Mod(Thaumcraft.MODID)
public class Thaumcraft {
    public static final String MODID = "thaumcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Thaumcraft(IEventBus modEventBus, ModContainer modContainer) {
        ModFluids.TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModRecipes.INGREDIENT_TYPES.register(modEventBus);
        ModRecipes.RECIPE_BOOK_CATEGORIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModFoci.register();
        ModFeatures.FEATURES.register(modEventBus);
        ModMobEffects.MOB_EFFECTS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(ModEntities::createAttributes);
        modEventBus.addListener(ModEntities::registerSpawnPlacements);
        modEventBus.addListener(ModCreativeTabs::addSpawnEggs);
        modEventBus.addListener(FMLCommonSetupEvent.class,
                event -> event.enqueueWork(() -> {
                    DispenserBlock.registerProjectileBehavior(ModItems.ALUMENTUM);
                    DispenserBlock.registerBehavior(ModItems.BUCKET_PURE, DispenseFluidContainer.getInstance());
                    DispenserBlock.registerBehavior(ModItems.BUCKET_DEATH, DispenseFluidContainer.getInstance());
                }));
        modEventBus.addListener(RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.VIS_GENERATOR.get(),
                            (tile, side) -> side == tile.getBlockState().getValue(BlockVisGenerator.FACING) ? tile.energy : null);
                    event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.CRUCIBLE.get(), (tile, side) -> tile.tank);
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SMELTER.get(), WorldlyContainerWrapper::new);
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.THAUMATORIUM.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
            event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.THAUMATORIUM_TOP.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
            event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.MIRROR.get(), (tile, side) -> tile.itemHandler);
            event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.PEDESTAL.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.RECHARGE_PEDESTAL.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.VOID_SIPHON.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.HUNGRY_CHEST.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.INFERNAL_FURNACE.get(), (tile, side) -> side == Direction.UP ? tile.input : null);
                    event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.EVERFULL_URN.get(), (tile, side) -> side == Direction.UP ? tile.tank : null);
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SPA.get(), WorldlyContainerWrapper::new);
                    event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.SPA.get(), (tile, side) -> tile.tank);
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.POTION_SPRAYER.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.GOLEM_BUILDER.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.WAND_WORKBENCH.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                    event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.RESEARCH_TABLE.get(), (tile, side) -> VanillaContainerWrapper.of(tile));
                });
        ModLoot.CONDITIONS.register(modEventBus);
        SpawnAllowed.CONDITIONS.register(modEventBus);
        ModLoot.MODIFIERS.register(modEventBus);
        RandomHeightPlacement.init();
        OreCountPlacement.TYPES.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, thaumcraft.init.ModConfig.SPEC);
        ModDustTriggers.init();
        ModResearch.init();
        modEventBus.addListener(DataPackRegistryEvent.NewRegistry.class,
                event -> event.dataPackRegistry(ResearchEntry.REGISTRY, ResearchEntry.CODEC, ResearchEntry.CODEC));
        if (!FMLEnvironment.isProduction()) {
            ModGameTests.register(modEventBus);
        }
    }
}
