package thaumcraft.client;

import java.util.List;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import org.joml.Vector4f;
import thaumcraft.Thaumcraft;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.client.color.AspectFilterItemTint;
import thaumcraft.client.color.AspectItemTint;
import thaumcraft.client.color.FocusItemTint;
import thaumcraft.client.color.GolemItemTint;
import thaumcraft.client.gui.BookRecipes;
import thaumcraft.client.gui.FocusRadial;
import thaumcraft.client.gui.GuiArcaneWorkbench;
import thaumcraft.client.gui.GuiConstruct;
import thaumcraft.client.gui.GuiFocalManipulator;
import thaumcraft.client.gui.GuiFocusPouch;
import thaumcraft.client.gui.GuiGolemBuilder;
import thaumcraft.client.gui.GuiHandMirror;
import thaumcraft.client.gui.GuiLogistics;
import thaumcraft.client.gui.GuiPech;
import thaumcraft.client.gui.GuiPlayerExpanded;
import thaumcraft.client.gui.GuiPotionSprayer;
import thaumcraft.client.gui.GuiResearchBrowser;
import thaumcraft.client.gui.GuiResearchTable;
import thaumcraft.client.gui.GuiSmelter;
import thaumcraft.client.gui.GuiSpa;
import thaumcraft.client.gui.GuiThaumatorium;
import thaumcraft.client.gui.GuiVoidSiphon;
import thaumcraft.client.gui.HudHandler;
import thaumcraft.client.gui.ResearchToast;
import thaumcraft.client.gui.SealBaseGUI;
import thaumcraft.client.gui.StructureRenderer;
import thaumcraft.client.lib.EnderShader;
import thaumcraft.client.renderers.entity.BaublesRenderLayer;
import thaumcraft.client.renderers.entity.LayerTainted;
import thaumcraft.client.renderers.entity.RenderArcaneBore;
import thaumcraft.client.renderers.entity.RenderBrainyZombie;
import thaumcraft.client.renderers.entity.RenderCultist;
import thaumcraft.client.renderers.entity.RenderCultistPortal;
import thaumcraft.client.renderers.entity.RenderEldritchCrab;
import thaumcraft.client.renderers.entity.RenderEldritchGolem;
import thaumcraft.client.renderers.entity.RenderEldritchGuardian;
import thaumcraft.client.renderers.entity.RenderEldritchOrb;
import thaumcraft.client.renderers.entity.RenderElectricOrb;
import thaumcraft.client.renderers.entity.RenderFallingTaint;
import thaumcraft.client.renderers.entity.RenderFireBat;
import thaumcraft.client.renderers.entity.RenderFluxRift;
import thaumcraft.client.renderers.entity.RenderFocusMine;
import thaumcraft.client.renderers.entity.RenderGolemDart;
import thaumcraft.client.renderers.entity.RenderGrapple;
import thaumcraft.client.renderers.entity.RenderInhabitedZombie;
import thaumcraft.client.renderers.entity.RenderMindSpider;
import thaumcraft.client.renderers.entity.RenderNoProjectile;
import thaumcraft.client.renderers.entity.RenderPech;
import thaumcraft.client.renderers.entity.RenderSpellBat;
import thaumcraft.client.renderers.entity.RenderTaintCrawler;
import thaumcraft.client.renderers.entity.RenderTaintSeed;
import thaumcraft.client.renderers.entity.RenderTaintacle;
import thaumcraft.client.renderers.entity.RenderThaumcraftGolem;
import thaumcraft.client.renderers.entity.RenderThaumicSlime;
import thaumcraft.client.renderers.entity.RenderTurretCrossbow;
import thaumcraft.client.renderers.entity.RenderTurretCrossbowAdvanced;
import thaumcraft.client.renderers.entity.RenderWisp;
import thaumcraft.client.renderers.item.JarFillProperty;
import thaumcraft.client.renderers.models.gear.CustomArmorExtension;
import thaumcraft.client.renderers.models.gear.ModelFortressArmor;
import thaumcraft.client.renderers.models.gear.ModelKnightArmor;
import thaumcraft.client.renderers.models.gear.ModelLeaderArmor;
import thaumcraft.client.renderers.models.gear.ModelRobe;
import thaumcraft.client.renderers.tile.TileBannerRenderer;
import thaumcraft.client.renderers.tile.TileBellowsRenderer;
import thaumcraft.client.renderers.tile.TileCentrifugeRenderer;
import thaumcraft.client.renderers.tile.TileCrucibleRenderer;
import thaumcraft.client.renderers.tile.TileDioptraRenderer;
import thaumcraft.client.renderers.tile.TileEssentiaStorageRenderer;
import thaumcraft.client.renderers.tile.TileFocalManipulatorRenderer;
import thaumcraft.client.renderers.tile.TileGolemBuilderRenderer;
import thaumcraft.client.renderers.tile.TileHoleRenderer;
import thaumcraft.client.renderers.tile.TileHungryChestRenderer;
import thaumcraft.client.renderers.tile.TileInfusionMatrixRenderer;
import thaumcraft.client.renderers.tile.TileJarBrainRenderer;
import thaumcraft.client.renderers.tile.TileMirrorRenderer;
import thaumcraft.client.renderers.tile.TilePatternCrafterRenderer;
import thaumcraft.client.renderers.tile.TilePedestalRenderer;
import thaumcraft.client.renderers.tile.TileResearchTableRenderer;
import thaumcraft.client.renderers.tile.TileThaumatoriumRenderer;
import thaumcraft.client.renderers.tile.TileTubeRenderer;
import thaumcraft.client.renderers.tile.TileVoidSiphonRenderer;
import thaumcraft.common.blocks.devices.BlockInlay;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.items.curios.ItemThaumonomicon;
import thaumcraft.common.lib.network.AuraPayload;
import thaumcraft.common.lib.network.KnowledgeGainPayload;
import thaumcraft.common.lib.network.LogisticsPayload;
import thaumcraft.common.lib.network.ResearchCompletePayload;
import thaumcraft.common.lib.network.ResearchReloadPayload;
import thaumcraft.common.lib.network.SealPayload;
import thaumcraft.common.tiles.devices.TileStabilizer;
import thaumcraft.common.tiles.essentia.TileTubeFilter;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModFluids;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMenus;
import thaumcraft.mixin.ModifiableBiomeInfoAccessor;

/** Client entry point. Port of 1.12.2 ClientProxy / ColorHandler. */
@Mod(value = Thaumcraft.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public class ThaumcraftClient {
    public ThaumcraftClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        ItemThaumonomicon.openScreen = () -> Minecraft.getInstance().setScreen(new GuiResearchBrowser());
    }

    @SubscribeEvent
    static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(ResearchCompletePayload.TYPE, (payload, context) -> {
            ResearchEntry entry = ResearchCategories.getResearch(context.player(), payload.key());
            if (entry != null) {
                Minecraft.getInstance().getToastManager().addToast(new ResearchToast(entry));
            }
        });
        event.register(ResearchReloadPayload.TYPE, (payload, context) ->
                ResearchCategories.replaceResearch(context.player().registryAccess(), payload.entries()));
        event.register(KnowledgeGainPayload.TYPE, (payload, context) -> HudHandler.onGain(payload));
        event.register(LogisticsPayload.TYPE, (payload, context) -> payload.handle(context.player()));
        event.register(SealPayload.TYPE, (payload, context) -> SealHandler.receive(context.player().level(), payload));
        event.register(AuraPayload.TYPE, (payload, context) -> HudHandler.aura = payload);
    }

    @SubscribeEvent
    static void registerPictures(RegisterPictureInPictureRenderersEvent event) {
        event.register(StructureRenderer.State.class, StructureRenderer::new);
    }

    @SubscribeEvent
    static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "hud"), HudHandler::render);
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "foci"), FocusRadial::render);
        event.wrapLayer(VanillaGuiLayers.ARMOR_LEVEL, vanilla -> (graphics, delta) -> HudHandler.renderArmorLevel(graphics, delta, vanilla));
    }

    @SubscribeEvent
    static void onScreen(ScreenEvent.Render.Post event) {
        if (Minecraft.getInstance().player != null) {
            HudHandler.renderOverlay(event.getGuiGraphics(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent
    static void onRecipes(RecipesReceivedEvent event) {
        BookRecipes.recipes = event.getRecipeMap();
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !mc.isPaused()) {
            HudHandler.tick(mc.player);
        }
    }

    /** 1.12 ColorHandler itemEssentiaColourHandler -> item model tint "thaumcraft:aspect". */
    @SubscribeEvent
    static void registerItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspect"), AspectItemTint.MAP_CODEC);
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspect_filter"), AspectFilterItemTint.MAP_CODEC);
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "focus"), FocusItemTint.MAP_CODEC);
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "golem"), GolemItemTint.MAP_CODEC);
    }

    /** The colours of the magical forest are data of the server, those of the old blue one are up to the player. */
    @SubscribeEvent
    static void paintForestBlue(ClientPlayerNetworkEvent.LoggingIn event) {
        if (ModConfig.BLUE_BIOME.get()) {
            event.getPlayer().registryAccess().lookupOrThrow(Registries.BIOME).getOptional(BiomeHandler.MAGICAL_FOREST).ifPresent(biome -> {
                BiomeSpecialEffects blue = new BiomeSpecialEffects.Builder().waterColor(biome.getWaterColor())
                        .grassColorOverride(0x66AACC).foliageColorOverride(0x77CCEE).build();
                ModifiableBiomeInfo.BiomeInfo info = biome.modifiableBiomeInfo().get();
                ((ModifiableBiomeInfoAccessor) biome.modifiableBiomeInfo()).setModifiedBiomeInfo(
                        new ModifiableBiomeInfo.BiomeInfo(info.climateSettings(), blue, info.generationSettings(), info.mobSpawnSettings()));
            });
        }
    }

    /** 1.12 ColorHandler: greatwood leaves use biome foliage colour, silverwood leaves stay white (untinted). */
    @SubscribeEvent
    static void registerBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.foliage()), ModBlocks.LEAVES_GREATWOOD.get());
        event.register(List.of(BlockTintSources.grassBlock()), ModBlocks.GRASS_AMBIENT.get());
        for (var candle : ModBlocks.CANDLES.values()) {
            event.register(List.of(BlockTintSources.constant(0xFF000000 | candle.get().dye.getMapColor().col)), candle.get());
        }
        // 1.12 tubeFilterColourHandler: tint index 1 = colour of the filtered aspect
        event.register(List.of(BlockTintSources.constant(-1), new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return level.getBlockEntity(pos) instanceof TileTubeFilter filter && filter.aspectFilter != null
                        ? 0xFF000000 | filter.aspectFilter.getColor() : -1;
            }
        }), ModBlocks.TUBE_FILTER.get());
        // 1.12 inlayColourHandler and stabilizerColourHandler: the brighter the more charge or energy
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return BlockInlay.color(state.getValue(BlockInlay.CHARGE));
            }

            @Override
            public Set<Property<?>> relevantProperties() {
                return Set.of(BlockInlay.CHARGE);
            }
        }), ModBlocks.INLAY.get());
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return BlockInlay.color(0);
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return BlockInlay.color(level.getBlockEntity(pos) instanceof TileStabilizer stabilizer ? stabilizer.getEnergy() : 0);
            }
        }), ModBlocks.STABILIZER.get());
        // 1.12 CrystalModel: tint index 0 = aspect colour
        for (var crystal : List.of(ModBlocks.CRYSTAL_AER, ModBlocks.CRYSTAL_IGNIS, ModBlocks.CRYSTAL_AQUA, ModBlocks.CRYSTAL_TERRA,
                ModBlocks.CRYSTAL_ORDO, ModBlocks.CRYSTAL_PERDITIO, ModBlocks.CRYSTAL_VITIUM)) {
            event.register(List.of(BlockTintSources.constant(0xFF000000 | crystal.get().aspect.getColor())), crystal.get());
        }
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CRUCIBLE.get(), TileCrucibleRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.JAR.get(), TileEssentiaStorageRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ALEMBIC.get(), TileEssentiaStorageRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.THAUMATORIUM.get(), TileThaumatoriumRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MIRROR.get(), TileMirrorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MIRROR_ESSENTIA.get(), TileMirrorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GOLEM_BUILDER.get(), TileGolemBuilderRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.JAR_BRAIN.get(), TileJarBrainRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BELLOWS.get(), TileBellowsRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CENTRIFUGE.get(), TileCentrifugeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TUBE_ONEWAY.get(), TileTubeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TUBE_VALVE.get(), TileTubeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TUBE_BUFFER.get(), TileTubeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PEDESTAL.get(), context -> new TilePedestalRenderer(context, 1.25F));
        event.registerBlockEntityRenderer(ModBlockEntities.RECHARGE_PEDESTAL.get(), context -> new TilePedestalRenderer(context, 1.5F));
        event.registerBlockEntityRenderer(ModBlockEntities.WAND_WORKBENCH.get(), TileFocalManipulatorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RESEARCH_TABLE.get(), TileResearchTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HOLE.get(), TileHoleRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.BANNER.get(), TileBannerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.INFUSION_MATRIX.get(), TileInfusionMatrixRenderer::new);
        event.registerEntityRenderer(ModEntities.FOCUS_PROJECTILE.get(), RenderNoProjectile::new);
        event.registerEntityRenderer(ModEntities.FOCUS_CLOUD.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.FOCUS_MINE.get(), RenderFocusMine::new);
        event.registerEntityRenderer(ModEntities.ALUMENTUM.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.CAUSALITY_COLLAPSER.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.FLUX_RIFT.get(), RenderFluxRift::new);
        event.registerEntityRenderer(ModEntities.FALLING_TAINT.get(), RenderFallingTaint::new);
        event.registerEntityRenderer(ModEntities.BOTTLE_TAINT.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.BRAINY_ZOMBIE.get(), RenderBrainyZombie::new);
        event.registerEntityRenderer(ModEntities.GIANT_BRAINY_ZOMBIE.get(), RenderBrainyZombie::new);
        event.registerEntityRenderer(ModEntities.WISP.get(), RenderWisp::new);
        event.registerEntityRenderer(ModEntities.FIREBAT.get(), RenderFireBat::new);
        event.registerEntityRenderer(ModEntities.SPELL_BAT.get(), RenderSpellBat::new);
        event.registerEntityRenderer(ModEntities.PECH.get(), RenderPech::new);
        event.registerEntityRenderer(ModEntities.MIND_SPIDER.get(), RenderMindSpider::new);
        event.registerEntityRenderer(ModEntities.THAUM_SLIME.get(), RenderThaumicSlime::new);
        event.registerEntityRenderer(ModEntities.TAINT_CRAWLER.get(), RenderTaintCrawler::new);
        event.registerEntityRenderer(ModEntities.TAINTACLE.get(), context -> new RenderTaintacle(context, 0.6F, 10));
        event.registerEntityRenderer(ModEntities.TAINTACLE_TINY.get(), context -> new RenderTaintacle(context, 0.2F, 6));
        event.registerEntityRenderer(ModEntities.CULTIST_KNIGHT.get(), context -> new RenderCultist(context, 1.0F));
        event.registerEntityRenderer(ModEntities.CULTIST_CLERIC.get(), context -> new RenderCultist(context, 1.0F));
        event.registerEntityRenderer(ModEntities.CULTIST_LEADER.get(), context -> new RenderCultist(context, 1.15F));
        event.registerEntityRenderer(ModEntities.CULTIST_PORTAL_GREATER.get(), context -> new RenderCultistPortal(context, 1.3F, 1.5F, 0.1F));
        event.registerEntityRenderer(ModEntities.CULTIST_PORTAL_LESSER.get(), context -> new RenderCultistPortal(context, 1.25F, 1.4F, 0.0F));
        event.registerEntityRenderer(ModEntities.GOLEM_ORB.get(), RenderElectricOrb::new);
        event.registerEntityRenderer(ModEntities.ELDRITCH_ORB.get(), RenderEldritchOrb::new);
        event.registerEntityRenderer(ModEntities.GRAPPLE.get(), RenderGrapple::new);
        event.registerEntityRenderer(ModEntities.GOLEM.get(), RenderThaumcraftGolem::new);
        event.registerEntityRenderer(ModEntities.GOLEM_DART.get(), RenderGolemDart::new);
        event.registerEntityRenderer(ModEntities.TURRET_BASIC.get(), RenderTurretCrossbow::new);
        event.registerEntityRenderer(ModEntities.TURRET_ADVANCED.get(), RenderTurretCrossbowAdvanced::new);
        event.registerEntityRenderer(ModEntities.ARCANE_BORE.get(), RenderArcaneBore::new);
        event.registerEntityRenderer(ModEntities.ELDRITCH_GUARDIAN.get(), context -> new RenderEldritchGuardian(context, 0.5F));
        event.registerEntityRenderer(ModEntities.ELDRITCH_WARDEN.get(), context -> new RenderEldritchGuardian(context, 0.6F));
        event.registerEntityRenderer(ModEntities.ELDRITCH_GOLEM.get(), RenderEldritchGolem::new);
        event.registerEntityRenderer(ModEntities.ELDRITCH_CRAB.get(), RenderEldritchCrab::new);
        event.registerEntityRenderer(ModEntities.INHABITED_ZOMBIE.get(), RenderInhabitedZombie::new);
        event.registerEntityRenderer(ModEntities.TAINTACLE_GIANT.get(), context -> new RenderTaintacle(context, 1.0F, 14));
        event.registerEntityRenderer(ModEntities.TAINT_SWARM.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.TAINT_SEED.get(), context -> new RenderTaintSeed(context, 0.4F));
        event.registerEntityRenderer(ModEntities.TAINT_SEED_PRIME.get(), context -> new RenderTaintSeed(context, 0.6F));
        event.registerBlockEntityRenderer(ModBlockEntities.VOID_SIPHON.get(), TileVoidSiphonRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HUNGRY_CHEST.get(), TileHungryChestRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DIOPTRA.get(), TileDioptraRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PATTERN_CRAFTER.get(), TilePatternCrafterRenderer::new);
        event.registerEntityRenderer(ModEntities.SPECIAL_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.FOLLOWING_ITEM.get(), ItemEntityRenderer::new);
    }

    /** 1.12 gave its blue picture of water the colour 0x77FFCCAA. Now that picture is grey, so the blue is in the colour. */
    private static final int PURIFYING_FLUID_COLOR = 0x77434DEA;
    private static final int LIQUID_DEATH_COLOR = 0xF0440099;

    @SubscribeEvent
    static void registerFluidModels(RegisterFluidModelsEvent event) {
        event.register(fluidModel("minecraft:block/water_still", "minecraft:block/water_flow", PURIFYING_FLUID_COLOR),
                ModFluids.PURIFYING_FLUID, ModFluids.FLOWING_PURIFYING_FLUID);
        event.register(fluidModel("thaumcraft:block/animatedglow", "thaumcraft:block/animatedglow", LIQUID_DEATH_COLOR),
                ModFluids.LIQUID_DEATH, ModFluids.FLOWING_LIQUID_DEATH);
        event.register(fluidModel("thaumcraft:block/flux_goo", "thaumcraft:block/flux_goo", -1), ModFluids.FLUX_GOO, ModFluids.FLOWING_FLUX_GOO);
    }

    private static FluidModel.Unbaked fluidModel(String still, String flowing, int color) {
        FluidTintSource tint = state -> color;
        return new FluidModel.Unbaked(new Material(Identifier.parse(still), true), new Material(Identifier.parse(flowing), true), null, tint);
    }

    private static final CustomArmorExtension FORTRESS_MODELS = new CustomArmorExtension(ModelFortressArmor::new);
    private static final CustomArmorExtension ROBE_MODELS = new CustomArmorExtension(ModelRobe::new);
    private static final CustomArmorExtension KNIGHT_MODELS = new CustomArmorExtension(ModelKnightArmor::new);
    private static final CustomArmorExtension LEADER_MODELS = new CustomArmorExtension(ModelLeaderArmor::new);

    /** The renderers are new, and so is the armor that they show. */
    @SubscribeEvent
    static void onRenderersLoaded(EntityRenderersEvent.AddLayers event) {
        FORTRESS_MODELS.clear();
        ROBE_MODELS.clear();
        KNIGHT_MODELS.clear();
        LEADER_MODELS.clear();
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            renderer.addLayer(new BaublesRenderLayer(renderer));
        }
    }

    @SubscribeEvent
    static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(fog(0xFFCCAA), ModFluids.PURIFYING_FLUID_TYPE.get());
        event.registerFluidType(fog(LIQUID_DEATH_COLOR), ModFluids.LIQUID_DEATH_TYPE.get());
        event.registerFluidType(fog(-1), ModFluids.FLUX_GOO_TYPE.get());
        event.registerItem(FORTRESS_MODELS, ModItems.FORTRESS_HELM, ModItems.FORTRESS_CHEST, ModItems.FORTRESS_LEGS);
        event.registerItem(ROBE_MODELS, ModItems.VOID_ROBE_HELM, ModItems.VOID_ROBE_CHEST, ModItems.VOID_ROBE_LEGS,
                ModItems.CRIMSON_ROBE_HELM, ModItems.CRIMSON_ROBE_CHEST, ModItems.CRIMSON_ROBE_LEGS);
        event.registerItem(KNIGHT_MODELS, ModItems.CRIMSON_PLATE_HELM, ModItems.CRIMSON_PLATE_CHEST, ModItems.CRIMSON_PLATE_LEGS);
        event.registerItem(LEADER_MODELS, ModItems.CRIMSON_PRAETOR_HELM, ModItems.CRIMSON_PRAETOR_CHEST, ModItems.CRIMSON_PRAETOR_LEGS);
    }

    /** 1.12 Forge BlockFluidBase.getFogColor: the colour of the fluid, but no thicker fog. */
    private static IClientFluidTypeExtensions fog(int color) {
        return new IClientFluidTypeExtensions() {
            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fog) {
                fog.set(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), fog.w);
            }
        };
    }

    @SubscribeEvent
    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        TileMirrorRenderer.PIPELINES.forEach(event::registerPipeline);
        event.registerPipeline(TileDioptraRenderer.GRID);
        event.registerPipeline(RenderEldritchGuardian.GHOST);
        event.registerPipeline(LayerTainted.PIPELINE);
        event.registerPipeline(RenderThaumcraftGolem.THROUGH_WALLS);
        EnderShader.PIPELINES.forEach(event::registerPipeline);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BAUBLES.get(), GuiPlayerExpanded::new);
        event.register(ModMenus.FOCUS_POUCH.get(), GuiFocusPouch::new);
        event.register(ModMenus.GOLEM_BUILDER.get(), GuiGolemBuilder::new);
        event.register(ModMenus.SEAL.get(), SealBaseGUI::new);
        event.register(ModMenus.LOGISTICS.get(), GuiLogistics::new);
        event.register(ModMenus.ARCANE_WORKBENCH.get(), GuiArcaneWorkbench::new);
        event.register(ModMenus.THAUMATORIUM.get(), GuiThaumatorium::new);
        event.register(ModMenus.HAND_MIRROR.get(), GuiHandMirror::new);
        event.register(ModMenus.SMELTER.get(), GuiSmelter::new);
        event.register(ModMenus.VOID_SIPHON.get(), GuiVoidSiphon::new);
        event.register(ModMenus.SPA.get(), GuiSpa::new);
        event.register(ModMenus.PECH.get(), GuiPech::new);
        event.register(ModMenus.CONSTRUCT.get(), GuiConstruct::new);
        event.register(ModMenus.POTION_SPRAYER.get(), GuiPotionSprayer::new);
        event.register(ModMenus.WAND_WORKBENCH.get(), GuiFocalManipulator::new);
        event.register(ModMenus.RESEARCH_TABLE.get(), GuiResearchTable::new);
    }

    @SubscribeEvent
    static void registerItemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "jar_fill"), JarFillProperty.MAP_CODEC);
    }
}
