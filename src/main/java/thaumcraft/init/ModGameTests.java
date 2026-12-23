package thaumcraft.init;

import com.google.common.collect.Multimaps;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpecialDates;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.api.golems.parts.GolemPart;
import thaumcraft.api.golems.seals.ISealConfigFilter;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.items.IArchitect;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.api.research.ItemRef;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ResearchEvent;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.api.research.theorycraft.AidBookshelf;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.api.research.theorycraft.TheorycraftManager;
import thaumcraft.common.blocks.basic.BlockBannerTC;
import thaumcraft.common.blocks.basic.BlockPillar;
import thaumcraft.common.blocks.crafting.BlockGolemBuilder;
import thaumcraft.common.blocks.devices.BlockArcaneEar;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.common.blocks.devices.BlockInlay;
import thaumcraft.common.blocks.devices.BlockVisBattery;
import thaumcraft.common.blocks.devices.BlockVisGenerator;
import thaumcraft.common.blocks.essentia.BlockSmelter;
import thaumcraft.common.blocks.essentia.BlockTube;
import thaumcraft.common.blocks.misc.BlockArcaneRail;
import thaumcraft.common.blocks.world.BlockLoot;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.blocks.world.taint.BlockFluxGoo;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.container.BaublesContainer;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.ContainerConstruct;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.container.ContainerFocusPouch;
import thaumcraft.common.container.ContainerGolemBuilder;
import thaumcraft.common.container.ContainerHandMirror;
import thaumcraft.common.container.ContainerLogistics;
import thaumcraft.common.container.ContainerPech;
import thaumcraft.common.container.ContainerPlayerExpanded;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.container.ContainerSpa;
import thaumcraft.common.container.ContainerVoidSiphon;
import thaumcraft.common.container.InventoryArcaneWorkbench;
import thaumcraft.common.container.SealBaseContainer;
import thaumcraft.common.entities.EntityFallingTaint;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.EntityFollowingItem;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.entities.ai.combat.EntityCritterAIAttackMelee;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.entities.construct.EntityPlacedConstruct;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;
import thaumcraft.common.entities.monster.EntityEldritchCrab;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.monster.EntityFireBat;
import thaumcraft.common.entities.monster.EntityGiantBrainyZombie;
import thaumcraft.common.entities.monster.EntityInhabitedZombie;
import thaumcraft.common.entities.monster.EntityMindSpider;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.EntitySpellBat;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.entities.monster.boss.EntityCultistLeader;
import thaumcraft.common.entities.monster.boss.EntityCultistPortalGreater;
import thaumcraft.common.entities.monster.boss.EntityEldritchGolem;
import thaumcraft.common.entities.monster.boss.EntityEldritchWarden;
import thaumcraft.common.entities.monster.boss.EntityTaintacleGiant;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.entities.monster.cult.EntityCultistCleric;
import thaumcraft.common.entities.monster.cult.EntityCultistKnight;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.common.entities.monster.mods.ChampionModifier;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.entities.monster.tainted.EntityTaintacleSmall;
import thaumcraft.common.entities.projectile.EntityAlumentum;
import thaumcraft.common.entities.projectile.EntityBottleTaint;
import thaumcraft.common.entities.projectile.EntityCausalityCollapser;
import thaumcraft.common.entities.projectile.EntityEldritchOrb;
import thaumcraft.common.entities.projectile.EntityFocusCloud;
import thaumcraft.common.entities.projectile.EntityFocusMine;
import thaumcraft.common.entities.projectile.EntityFocusProjectile;
import thaumcraft.common.entities.projectile.EntityGolemDart;
import thaumcraft.common.entities.projectile.EntityGolemOrb;
import thaumcraft.common.entities.projectile.EntityGrapple;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.common.golems.ItemGolemPlacer;
import thaumcraft.common.golems.seals.ItemSealPlacer;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.items.armor.ItemBootsTraveller;
import thaumcraft.common.items.armor.ItemCultistRobeArmor;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.items.baubles.ItemVerdantCharm;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.items.casters.ItemCaster;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.casters.ItemFocusPouch;
import thaumcraft.common.items.casters.foci.FocusEffectAir;
import thaumcraft.common.items.casters.foci.FocusEffectBreak;
import thaumcraft.common.items.casters.foci.FocusEffectCurse;
import thaumcraft.common.items.casters.foci.FocusEffectEarth;
import thaumcraft.common.items.casters.foci.FocusEffectExchange;
import thaumcraft.common.items.casters.foci.FocusEffectFire;
import thaumcraft.common.items.casters.foci.FocusEffectFlux;
import thaumcraft.common.items.casters.foci.FocusEffectFrost;
import thaumcraft.common.items.casters.foci.FocusEffectHeal;
import thaumcraft.common.items.casters.foci.FocusEffectRift;
import thaumcraft.common.items.casters.foci.FocusMediumBolt;
import thaumcraft.common.items.casters.foci.FocusMediumCloud;
import thaumcraft.common.items.casters.foci.FocusMediumMine;
import thaumcraft.common.items.casters.foci.FocusMediumPlan;
import thaumcraft.common.items.casters.foci.FocusMediumSpellBat;
import thaumcraft.common.items.casters.foci.FocusMediumTouch;
import thaumcraft.common.items.casters.foci.FocusModScatter;
import thaumcraft.common.items.casters.foci.FocusModSplitTarget;
import thaumcraft.common.items.curios.ItemCurio;
import thaumcraft.common.items.curios.ItemLootBag;
import thaumcraft.common.items.curios.ItemPrimordialPearl;
import thaumcraft.common.items.curios.ItemThaumonomicon;
import thaumcraft.common.items.tools.ItemElementalShovel;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock;
import thaumcraft.common.lib.crafting.EnchantedIngredient;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.events.BlockBreaker;
import thaumcraft.common.lib.events.EntityEvents;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.common.lib.events.PlayerEvents;
import thaumcraft.common.lib.events.SpecialArmorEvents;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.ResearchReloadPayload;
import thaumcraft.common.lib.potions.Incurable;
import thaumcraft.common.lib.potions.WarpPotion;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.research.theorycraft.AidGlyphedStone;
import thaumcraft.common.lib.research.theorycraft.CardSculpting;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.lib.utils.InventoryUtils.InvFilter;
import thaumcraft.common.lib.utils.LootBags;
import thaumcraft.common.tiles.crafting.FocusTree;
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
import thaumcraft.common.tiles.devices.TileMirrorBase;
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
import thaumcraft.common.tiles.essentia.TileTubeValve;
import thaumcraft.common.tiles.misc.TileBanner;
import thaumcraft.common.world.ChunkRegeneration;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.common.world.biomes.MagicalForests;
import thaumcraft.common.world.objects.WorldGenBigMagicTree;
import thaumcraft.common.world.objects.WorldGenGreatwoodTrees;
import thaumcraft.common.world.objects.WorldGenMound;
import thaumcraft.common.world.objects.WorldGenSilverwoodTrees;
import thaumcraft.common.world.objects.WorldGenSurface;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModDataComponents;

/** Server-side checks run by {@code ./gradlew runGameTestServer}. Registered in the dev environment only. */
public final class ModGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Thaumcraft.MODID);
    private static final BlockPos TABLE = BlockPos.ZERO;
    /** Takes energy in every lodestone: vanilla has nothing that does. */
    private static final SimpleEnergyHandler MACHINE = new SimpleEnergyHandler(1_000_000);

    static {
        test("arcane_craft_spends_vis_and_crystals", ModGameTests::arcaneCraft);
        test("arcane_result_locked_without_vis", ModGameTests::arcaneWithoutVis);
        test("arcane_shift_click_stops_when_vis_runs_out", ModGameTests::arcaneShiftClick);
        test("arcane_two_players_no_duplication", ModGameTests::arcaneTwoPlayers);
        test("arcane_workbench_crafts_vanilla_recipes", ModGameTests::vanillaRecipe);
        test("arcane_workbench_charger_shares_cost", ModGameTests::charger);
        test("recipe_aspects", ModGameTests::recipeAspects);
        test("salis_mundus_transmutes", ModGameTests::salisMundus);
        test("crystal_attaches_and_breaks", ModGameTests::crystal);
        test("smelter_drips_into_alembics", ModGameTests::smelter);
        test("phial_moves_essentia", ModGameTests::phial);
        test("jar_label_filters", ModGameTests::jarLabel);
        test("jar_item_keeps_contents", ModGameTests::jarItem);
        test("void_jar_swallows_overflow", ModGameTests::voidJar);
        test("void_jar_recipe_keeps_contents", ModGameTests::voidJarRecipe);
        test("tubes_carry_essentia", ModGameTests::tubes);
        test("tube_valve_and_filter", ModGameTests::tubeValveAndFilter);
        test("tube_oneway_and_restrict", ModGameTests::tubeOnewayAndRestrict);
        test("tube_buffer_with_bellows", ModGameTests::tubeBuffer);
        test("tube_clicks", ModGameTests::tubeClicks);
        test("centrifuge_splits_essentia", ModGameTests::centrifuge);
        test("transfusers_move_essentia", ModGameTests::transfusers);
        test("smelter_attachments", ModGameTests::smelterAttachments);
        test("bellows_speed_up_furnace", ModGameTests::bellowsFurnace);
        test("brain_jar_eats_experience", ModGameTests::brainJar);
        test("thaumatorium_brews_alone", ModGameTests::thaumatorium);
        test("mirrors_carry_items", ModGameTests::mirrors);
        test("hand_mirror_sends_items", ModGameTests::handMirror);
        test("essentia_mirror_reaches_jars", ModGameTests::essentiaMirror);
        test("label_recipes", ModGameTests::labelRecipes);
        test("alumentum_explodes", ModGameTests::alumentum);
        test("nitor_heats_crucible", ModGameTests::nitor);
        test("salis_mundus_recipe", ModGameTests::salisMundusRecipe);
        test("crystal_drops", ModGameTests::crystalDrops);
        test("crystal_grows_and_dissolves", ModGameTests::crystalGrowth);
        test("crystals_generate_on_rock", ModGameTests::crystalFeature);
        test("biomes_have_ores_and_crystals", ModGameTests::biomeFeatures);
        test("greatwood_grows", ModGameTests::greatwood);
        test("silverwood_grows", ModGameTests::silverwood);
        test("trees_need_room_and_soil", ModGameTests::blockedTrees);
        test("silverwood_leaves_refill_vis", ModGameTests::silverwoodLeaves);
        test("plants_soil_and_recipes", ModGameTests::plants);
        test("infusion_altar_from_dust", ModGameTests::altarFromDust);
        test("infusion_crafts_crystal", ModGameTests::infusion);
        test("infusion_surroundings", ModGameTests::altarSurroundings);
        test("infusion_goes_wrong", ModGameTests::infusionInstability);
        test("infusion_survives_reload", ModGameTests::infusionReload);
        test("pedestal_holds_one_item", ModGameTests::pedestal);
        test("primordial_pearl_wears_off", ModGameTests::primordialPearl);
        test("recharge_pedestal_charges_boots", ModGameTests::rechargePedestal);
        test("traveller_boots_move_player", ModGameTests::travellerBoots);
        test("arcane_lamp_spreads_light", ModGameTests::lampArcane);
        test("lamp_of_growth_feeds_plants", ModGameTests::lampGrowth);
        test("lamp_of_fertility_pairs_animals", ModGameTests::lampFertility);
        test("levitator_lifts_and_changes_range", ModGameTests::levitator);
        test("flux_opens_a_rift", ModGameTests::riftOpens);
        test("flux_rift_grows_and_tears", ModGameTests::riftLives);
        test("flux_rift_collapses", ModGameTests::riftCollapses);
        test("void_siphon_makes_seeds", ModGameTests::voidSiphon);
        test("loot_bags_and_urns", ModGameTests::loot);
        test("flux_sponge_drains", ModGameTests::fluxSponge);
        test("inlay_carries_charge", ModGameTests::inlay);
        test("stabilizer_holds_item", ModGameTests::stabilizer);
        test("vis_battery_follows_aura", ModGameTests::visBattery);
        test("vis_generator_feeds_machine", ModGameTests::visGenerator);
        test("condenser_drains_flux", ModGameTests::condenser);
        test("dust_builds_infernal_furnace", ModGameTests::infernalFurnaceBuild);
        test("infernal_furnace_smelts", ModGameTests::infernalFurnace);
        test("hungry_chest_eats", ModGameTests::hungryChest);
        test("redstone_relay_has_knobs", ModGameTests::redstoneRelay);
        test("arcane_ear_hears_notes", ModGameTests::arcaneEar);
        test("dioptra_shows_aura", ModGameTests::dioptra);
        test("pattern_crafter_crafts", ModGameTests::patternCrafter);
        test("everfull_urn_gives_water", ModGameTests::everfullUrn);
        test("triple_meat_treat_needs_three_meats", ModGameTests::tripleMeatTreat);
        test("fluids_flow_as_before", ModGameTests::fluidFlows);
        test("liquid_death_dissolves", ModGameTests::liquidDeath);
        test("purifying_fluid_and_soap", ModGameTests::purifyingBath);
        test("spa_fills_bath", ModGameTests::spa);
        test("potion_sprayer_copies_potion", ModGameTests::potionSprayer);
        test("taint_spreads_near_a_seed", ModGameTests::taintSpreads);
        test("taint_fibres_hold_on", ModGameTests::taintFibres);
        test("taint_crust_falls", ModGameTests::taintCrustFalls);
        test("flux_goo_flows_and_breeds", ModGameTests::fluxGoo);
        test("taint_seed_grows_tentacles", ModGameTests::taintSeed);
        test("taint_creatures", ModGameTests::taintCreatures);
        test("taint_drops", ModGameTests::taintDrops);
        test("wisps_zap", ModGameTests::wisp);
        test("firebats_explode", ModGameTests::fireBat);
        test("mind_spiders_come_with_warp", ModGameTests::mindSpider);
        test("angry_zombies_grow", ModGameTests::angryZombies);
        test("pechs_collect_and_trade", ModGameTests::pech);
        test("pech_wand_teaches", ModGameTests::pechWand);
        test("axe_fells_from_the_far_end", ModGameTests::burrowing);
        test("crusher_digs_three_by_three", ModGameTests::destructiveAndRefining);
        test("sword_arcs_and_harvests_essence", ModGameTests::arcingAndEssence);
        test("elemental_tools_work", ModGameTests::elementalWork);
        test("infusion_enchants_tools", ModGameTests::infusionEnchanting);
        test("fortress_and_void_robes_protect", ModGameTests::specialArmor);
        test("fortress_masks_work", ModGameTests::fortressMasks);
        test("bauble_slots", ModGameTests::baubleSlots);
        test("bauble_powers", ModGameTests::baublePowers);
        test("runic_shield", ModGameTests::runicShield);
        test("focus_casting", ModGameTests::focusCasting);
        test("focus_effects", ModGameTests::focusEffects);
        test("focus_breaking", ModGameTests::focusBreaking);
        test("focus_projectiles", ModGameTests::focusProjectiles);
        test("focus_pouch", ModGameTests::focusPouch);
        test("focus_tree_builds_plans", ModGameTests::focusTree);
        test("focal_manipulator_makes_a_focus", ModGameTests::focalManipulator);
        test("focus_plan_covers_an_area", ModGameTests::focusPlan);
        test("focus_rift_opens_a_tunnel", ModGameTests::focusRift);
        test("focus_exchange_swaps_blocks", ModGameTests::focusExchange);
        test("focus_cloud_lingers", ModGameTests::focusCloud);
        test("focus_mine_waits", ModGameTests::focusMine);
        test("spell_bat_bites", ModGameTests::spellBat);
        test("cult_gear", ModGameTests::cultistGear);
        test("cultists_stand_together", ModGameTests::cultists);
        test("golem_orb_follows", ModGameTests::golemOrb);
        test("lesser_portal_wakes", ModGameTests::lesserPortal);
        test("greater_portal_brings_praetor", ModGameTests::greaterPortal);
        test("cultists_drop_rites", ModGameTests::crimsonRites);
        test("warp_opens_portal", ModGameTests::warpPortal);
        test("banner_painted", ModGameTests::banner);
        test("eldritch_guardian_throws", ModGameTests::guardian);
        test("outer_lands_shield", ModGameTests::outerLands);
        test("eldritch_crab_on_heads", ModGameTests::crab);
        test("husk_leaves_crab", ModGameTests::husk);
        test("eldritch_golem_loses_head", ModGameTests::eldritchGolem);
        test("eldritch_warden_frenzy", ModGameTests::warden);
        test("giant_taintacle", ModGameTests::giantTaintacle);
        test("mist_brings_guardians", ModGameTests::mistGuardians);
        test("champion_defence", ModGameTests::championDefence);
        test("champion_attack", ModGameTests::championAttack);
        test("champion_spawn", ModGameTests::championSpawn);
        test("tainted_creature", ModGameTests::taintedCreature);
        test("grapple_reels_in", ModGameTests::grapple);
        test("grapple_gun_and_dart", ModGameTests::grappleGun);
        test("golem_parts", ModGameTests::golemParts);
        test("golem_orders", ModGameTests::golemOrders);
        test("golem_fights", ModGameTests::golemFights);
        test("golem_walks", ModGameTests::golemWalks);
        test("seals_move_items", ModGameTests::sealsMoveItems);
        test("seals_break_and_harvest", ModGameTests::sealsBreakAndHarvest);
        test("seals_fight", ModGameTests::sealsFight);
        test("seal_settings", ModGameTests::sealSettings);
        test("golem_press_build", ModGameTests::golemPressBuild);
        test("golem_press_work", ModGameTests::golemPressWork);
        test("golem_logistics", ModGameTests::golemLogistics);
        test("golem_bell", ModGameTests::golemBell);
        test("old_bugs_stay_fixed", ModGameTests::oldBugsFixed);
        test("turret_shoots", ModGameTests::turretShoots);
        test("turret_chooses", ModGameTests::turretChooses);
        test("arcane_rail", ModGameTests::arcaneRail);
        test("arcane_bore_digs", ModGameTests::arcaneBore);
        test("magical_forest_share", ModGameTests::magicalForestShare);
        test("magical_forest_grows", ModGameTests::magicalForestGrows);
        test("mound", ModGameTests::mound);
        test("command_teaches", ModGameTests::commandTeaches);
        test("research_reloads", ModGameTests::researchReloads);
        test("research_event_stops", ModGameTests::researchEventStops);
        test("label_keeps_phial", ModGameTests::labelKeepsPhial);
        test("blueprint_parts", ModGameTests::blueprintParts);
        test("names_are_translated", ModGameTests::namesAreTranslated);
        test("tainted_brains", ModGameTests::taintedBrains);
        test("languages_match", ModGameTests::languagesMatch);
        test("gear_has_the_old_numbers", ModGameTests::gearNumbers);
        test("void_gear_mends_and_saps", ModGameTests::voidGear);
        test("robes_and_goggles_save_vis", ModGameTests::robesAndGoggles);
        test("goggles_read_the_matrix", ModGameTests::gogglesText);
        test("mobs_live_in_their_biomes", ModGameTests::mobSpawns);
        test("flux_taint_hurts_the_living", ModGameTests::fluxTaint);
    }

    static {
        test("research_entries_are_sound", ModGameTests::researchEntries);
        test("research_locks_recipes", ModGameTests::researchLocks);
        test("research_goes_through_stages", ModGameTests::researchStages);
        test("thaumometer_scans", ModGameTests::scanning);
        test("research_gives_warp", ModGameTests::researchWarp);
        test("thaumometer_scans_enchantments_and_effects", ModGameTests::scanMagic);
        test("thaumometer_scans_the_sky", ModGameTests::scanSky);
        test("crucible_pipes_and_flux", ModGameTests::cruciblePipes);
        test("porous_stone_hides_things", ModGameTests::porousStone);
        test("milk_does_not_cure_warp", ModGameTests::milk);
        test("warp_events_strike", ModGameTests::warpEvents);
        test("dust_finds_turned_structures", ModGameTests::turnedStructure);
        test("old_chunks_regenerate", ModGameTests::regeneration);
        test("bookshelf_becomes_thaumonomicon", ModGameTests::thaumonomicon);
        test("table_becomes_research_table", ModGameTests::tableToResearchTable);
        test("research_table_makes_theories", ModGameTests::theory);
        test("theorycraft_cards_work", ModGameTests::theorycraftCards);
        test("theory_totals_and_penalty", ModGameTests::finishTheory);
    }

    private ModGameTests() {}

    /** The game waits only for the chunk of the structure, but the tests reach into the ones around it. */
    private static void test(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register(name, () -> helper -> {
            ServerLevel level = helper.getLevel();
            List<ChunkPos> around = ChunkPos.rangeClosed(ChunkPos.containing(helper.absolutePos(BlockPos.ZERO)), 1).toList();
            around.forEach(pos -> level.setChunkForced(pos.x(), pos.z(), true));
            helper.startSequence()
                    .thenWaitUntil(() -> {
                        boolean ready = around.stream().allMatch(level::areEntitiesActuallyLoadedAndTicking);
                        // the test server ticks as fast as it can, the disk needs real time
                        if (!ready) LockSupport.parkNanos(5_000_000L);
                        helper.assertTrue(ready, "chunks not ready");
                    })
                    .thenExecute(() -> {
                        // the tests run one by one in any order, a few blocks apart: nothing of the last ones may reach in
                        BlockPos table = helper.absolutePos(TABLE);
                        for (BlockPos pos : BlockPos.betweenClosed(table.offset(-16, -2, -16), table.offset(16, 30, 16))) {
                            if (!level.getBlockState(pos).isAir()) {
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                            }
                        }
                        List<Entity> left = new ArrayList<>();
                        level.getAllEntities().forEach(left::add);
                        left.stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
                    TaintHelper.seeds(level).clear();
                        test.accept(helper);
                    });
        });
    }

    public static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(RegisterCapabilitiesEvent.class, event ->
                event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, tile, side) -> MACHINE, Blocks.LODESTONE));
        modEventBus.addListener(RegisterGameTestsEvent.class, event -> {
            // one batch each: the tests share the chunk aura
            for (DeferredHolder<Consumer<GameTestHelper>, ? extends Consumer<GameTestHelper>> function : FUNCTIONS.getEntries()) {
                Holder<TestEnvironmentDefinition<?>> batch = event.registerEnvironment(function.getId());
                event.registerTest(function.getId(), new FunctionGameTestInstance(function.unwrapKey().orElseThrow(),
                        new TestData<>(batch, Identifier.withDefaultNamespace("empty"), 1000, 0, true)));
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private static TileArcaneWorkbench placeTable(GameTestHelper helper, float vis) {
        helper.setBlock(TABLE, ModBlocks.ARCANE_WORKBENCH.get());
        setVis(helper, vis);
        return helper.getBlockEntity(TABLE, TileArcaneWorkbench.class);
    }

    private static void setVis(GameTestHelper helper, float vis) {
        BlockPos pos = helper.absolutePos(TABLE);
        AuraHelper.drainVis(helper.getLevel(), pos, Float.MAX_VALUE, false);
        AuraHelper.addVis(helper.getLevel(), pos, vis);
    }

    /** simple mechanism (10 vis, 1 ignis, 1 aqua): brass plates above and below, iron - stick - iron. */
    private static void fillMechanism(TileArcaneWorkbench tile, int sets) {
        for (int slot : new int[] {1, 7}) {
            tile.inventoryCraft.setItem(slot, new ItemStack(ModItems.PLATE_BRASS.get(), sets));
        }
        for (int slot : new int[] {3, 5}) {
            tile.inventoryCraft.setItem(slot, new ItemStack(ModItems.PLATE_IRON.get(), sets));
        }
        tile.inventoryCraft.setItem(4, new ItemStack(Items.STICK, sets));
        setCrystals(tile, Aspect.FIRE, sets);
        setCrystals(tile, Aspect.WATER, sets);
    }

    private static void setCrystals(TileArcaneWorkbench tile, Aspect aspect, int count) {
        tile.inventoryCraft.setItem(InventoryArcaneWorkbench.GRID_SIZE + InventoryArcaneWorkbench.CRYSTALS.indexOf(aspect),
                ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect).copyWithCount(count));
    }

    /** A player who knows all the research, so that nothing is locked. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        ResearchManager.addResearch(player, "!gotdream");
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            ItemThaumonomicon.learnWithParents(player, entry.key());
        }
        return player;
    }

    private static ServerPlayer novice(GameTestHelper helper) {
        return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
    }

    private static ContainerArcaneWorkbench open(TileArcaneWorkbench tile, ServerPlayer player) {
        ContainerArcaneWorkbench menu = new ContainerArcaneWorkbench(1, player.getInventory(), tile);
        player.containerMenu = menu;
        return menu;
    }

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count, String what) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count, what + ": expected " + count + "x " + item + ", got " + stack);
    }

    // ------------------------------------------------------------------ tests

    private static void arcaneCraft(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 2);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        helper.assertValueEqual(menu.getVisCost(), 10, "vis cost");
        helper.assertTrue(menu.needsCrystal(1) && menu.needsCrystal(2) && !menu.needsCrystal(0), "only ignis and aqua are highlighted");

        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), ModItems.MECHANISM_SIMPLE.get(), 1, "crafted");
        helper.assertValueEqual(tile.getAura(), 90, "aura after crafting");
        for (int slot : new int[] {1, 3, 4, 5, 7, 10, 11}) {
            helper.assertValueEqual(tile.inventoryCraft.getItem(slot).getCount(), 1, "slot " + slot);
        }

        // without crystals the same grid is no arcane recipe
        setCrystals(tile, Aspect.FIRE, 0);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "no result without ignis crystals");
        helper.succeed();
    }

    private static void arcaneWithoutVis(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 9);
        fillMechanism(tile, 1);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        assertStack(helper, menu.getSlot(0).getItem(), ModItems.MECHANISM_SIMPLE.get(), 1, "result preview");
        for (ContainerInput input : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.SWAP, ContainerInput.THROW)) {
            menu.clicked(0, 0, input, player);
            helper.assertTrue(menu.getCarried().isEmpty() && player.getInventory().isEmpty(), "nothing taken by " + input);
        }
        helper.assertValueEqual(tile.inventoryCraft.getItem(4).getCount(), 1, "sticks left");
        helper.assertValueEqual(tile.getAura(), 9, "aura untouched");
        helper.succeed();
    }

    private static void arcaneShiftClick(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 25);
        fillMechanism(tile, 5);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(player.getInventory().countItem(ModItems.MECHANISM_SIMPLE.get()), 2, "mechanisms for 25 vis");
        helper.assertValueEqual(tile.inventoryCraft.getItem(4).getCount(), 3, "sticks left");
        helper.assertValueEqual(tile.getAura(), 5, "aura left");
        helper.succeed();
    }

    private static void arcaneTwoPlayers(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 1);
        ServerPlayer first = player(helper);
        ServerPlayer second = player(helper);
        ContainerArcaneWorkbench firstMenu = open(tile, first);
        ContainerArcaneWorkbench secondMenu = open(tile, second);
        firstMenu.clicked(0, 0, ContainerInput.PICKUP, first);
        secondMenu.clicked(0, 0, ContainerInput.PICKUP, second);
        assertStack(helper, firstMenu.getCarried(), ModItems.MECHANISM_SIMPLE.get(), 1, "first player");
        helper.assertTrue(secondMenu.getCarried().isEmpty(), "second player got a free item");
        helper.succeed();
    }

    private static void vanillaRecipe(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        tile.inventoryCraft.setItem(0, new ItemStack(Items.OAK_LOG, 3));
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), Items.OAK_PLANKS, 4, "crafted");
        helper.assertValueEqual(tile.inventoryCraft.getItem(0).getCount(), 2, "logs left");
        helper.assertValueEqual(tile.getAura(), 100, "aura untouched");
        helper.succeed();
    }

    /** Exact, unlike {@code getAura}: its running (int) of a float sum can be off by one, as in 1.12. */
    private static double auraOf3x3(GameTestHelper helper) {
        double sum = 0.0;
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                sum += AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE).offset(x, 0, z));
            }
        }
        return sum;
    }

    private static void charger(GameTestHelper helper) {
        // other tests may have drained the neighbours, and 1.12 rounds in its favour when a chunk runs dry
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                AuraHelper.addVis(helper.getLevel(), helper.absolutePos(TABLE).offset(x, 0, z), 100);
            }
        }
        TileArcaneWorkbench tile = placeTable(helper, 100);
        helper.setBlock(TABLE.above(), ModBlocks.ARCANE_WORKBENCH_CHARGER.get());
        helper.assertTrue(tile.getAura() > 100, "the charger reaches neighbouring chunks: " + tile.getAura());
        double before = auraOf3x3(helper);
        tile.spendAura(90);
        helper.assertValueEqual(auraOf3x3(helper), before - 90.0, "aura of the 3x3 chunks");
        float here = AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE));
        helper.assertTrue(here >= 90.0F, "own chunk paid only its share, has " + here);

        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockNotPresent(ModBlocks.ARCANE_WORKBENCH_CHARGER.get(), TABLE.above());
        helper.succeed();
    }

    private static void recipeAspects(GameTestHelper helper) {
        // crucible: iron ingot (metallum 15) + (int) sqrt(5) of praecantatio and terra
        var thaumium = AspectHelper.getObjectAspects(new ItemStack(ModItems.INGOT_THAUMIUM.get()));
        helper.assertValueEqual(thaumium.getAmount(Aspect.METAL), 15, "thaumium metallum");
        helper.assertValueEqual(thaumium.getAmount(Aspect.MAGIC), 2, "thaumium praecantatio");
        helper.assertValueEqual(thaumium.getAmount(Aspect.EARTH), 2, "thaumium terra");
        // arcane: (int) sqrt(1 + 10 / 2) praecantatio for the vis
        var mechanism = AspectHelper.getObjectAspects(new ItemStack(ModItems.MECHANISM_SIMPLE.get()));
        helper.assertValueEqual(mechanism.getAmount(Aspect.MAGIC), 2, "simple mechanism praecantatio");
        // the curios are listed by hand in the data map
        for (var item : ModItems.ITEMS.getEntries())
            if (item.get() instanceof ItemCurio)
                helper.assertTrue(AspectHelper.getObjectAspects(new ItemStack(item.get())).getAmount(Aspect.MIND) >= 15, item.getId() + " cognitio");
        helper.succeed();
    }

    private static void salisMundus(GameTestHelper helper) {
        BlockPos cauldron = TABLE.above();
        helper.setBlock(TABLE, Blocks.CRAFTING_TABLE);
        helper.setBlock(cauldron, Blocks.CAULDRON);
        ServerPlayer player = player(helper);
        ItemStack dust = new ItemStack(ModItems.SALIS_MUNDUS.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        for (BlockPos pos : List.of(TABLE, cauldron)) {
            BlockPos absolute = helper.absolutePos(pos);
            dust.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        }
        helper.assertValueEqual(dust.getCount(), 1, "salis mundus left");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(ModBlocks.ARCANE_WORKBENCH.get(), TABLE);
            helper.assertBlockPresent(ModBlocks.CRUCIBLE.get(), cauldron);
        });
    }

    private static void crystal(GameTestHelper helper) {
        BlockPos crystal = TABLE.above();
        helper.setBlock(TABLE, Blocks.STONE);
        // what /setblock does: the default state has no face set yet
        helper.setBlock(crystal, Block.updateFromNeighbourShapes(ModBlocks.CRYSTAL_IGNIS.get().defaultBlockState(), helper.getLevel(), helper.absolutePos(crystal)));
        helper.assertBlockPresent(ModBlocks.CRYSTAL_IGNIS.get(), crystal);
        helper.assertBlockProperty(crystal, BlockStateProperties.DOWN, true);
        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockNotPresent(ModBlocks.CRYSTAL_IGNIS.get(), crystal);
        helper.succeed();
    }

    // ------------------------------------------------------------------ essentia

    private static InteractionResult useFirst(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false)));
    }

    private static TileJarFillable placeJar(GameTestHelper helper, Block jar, Aspect aspect, int amount) {
        helper.setBlock(TABLE, jar);
        TileJarFillable tile = helper.getBlockEntity(TABLE, TileJarFillable.class);
        tile.addToContainer(aspect, amount);
        return tile;
    }

    private static void smelter(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.SMELTER_THAUMIUM.get());
        helper.setBlock(TABLE.above(), ModBlocks.ALEMBIC.get());
        helper.setBlock(TABLE.above(2), ModBlocks.ALEMBIC.get());
        TileSmelter smelter = helper.getBlockEntity(TABLE, TileSmelter.class);
        TileAlembic lower = helper.getBlockEntity(TABLE.above(), TileAlembic.class);
        TileAlembic upper = helper.getBlockEntity(TABLE.above(2), TileAlembic.class);
        // the lower alembic only takes ignis, so the metallum of the ingot goes to the upper one
        lower.aspectFilter = Aspect.FIRE;
        smelter.setItem(0, new ItemStack(Items.IRON_INGOT));
        smelter.setItem(1, new ItemStack(ModItems.ALUMENTUM.get(), 2));
        helper.assertTrue(!smelter.canPlaceItem(1, new ItemStack(Items.IRON_INGOT)), "iron is no fuel");
        helper.succeedWhen(() -> {
            helper.assertTrue(smelter.getItem(0).isEmpty(), "ingot not smelted yet");
            assertStack(helper, smelter.getItem(1), ModItems.ALUMENTUM.get(), 1, "fuel left");
            helper.assertBlockProperty(TABLE, BlockSmelter.ENABLED, true);
            helper.assertTrue(upper.aspect == Aspect.METAL && upper.amount >= 2, "upper alembic: " + upper.amount + " " + upper.aspect);
            helper.assertValueEqual(lower.amount, 0, "lower alembic");
            helper.assertTrue(upper.amount + smelter.aspects.visSize() <= 15, "essentia out of nothing");
        });
    }

    private static void phial(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 15);
        ServerPlayer player = player(helper);
        useFirst(helper, player, new ItemStack(ModItems.PHIAL.get()), TABLE, Direction.UP);
        ItemStack filled = player.getMainHandItem();
        AspectList contents = AspectHelper.getObjectAspects(filled);
        helper.assertTrue(contents != null && contents.visSize() == 10 && contents.getAmount(Aspect.FIRE) == 10, "filled phial: " + contents);
        helper.assertValueEqual(jar.amount, 5, "left in the jar");
        useFirst(helper, player, new ItemStack(ModItems.PHIAL.get()), TABLE, Direction.UP);
        helper.assertTrue(!player.getMainHandItem().has(ModDataComponents.ASPECTS), "5 points are not enough for a phial");
        useFirst(helper, player, ModItems.PHIAL.get().makeStack(Aspect.WATER), TABLE, Direction.UP);
        helper.assertValueEqual(jar.amount, 5, "aqua does not go into an ignis jar");
        useFirst(helper, player, filled, TABLE, Direction.UP);
        helper.assertValueEqual(jar.amount, 15, "poured back");
        helper.assertTrue(player.getMainHandItem().is(ModItems.PHIAL) && !player.getMainHandItem().has(ModDataComponents.ASPECTS), "empty phial back");
        helper.succeed();
    }

    private static void jarLabel(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 0);
        ServerPlayer player = player(helper);
        ItemStack labels = new ItemStack(ModItems.LABEL.get(), 2);
        useFirst(helper, player, labels, TABLE, Direction.NORTH);
        helper.assertValueEqual(labels.getCount(), 2, "a blank label does not stick to an empty jar");
        ModItems.LABEL.get().setAspects(labels, new AspectList().add(Aspect.WATER, 1));
        useFirst(helper, player, labels, TABLE, Direction.NORTH);
        helper.assertValueEqual(labels.getCount(), 1, "label used");
        helper.assertValueEqual(jar.addToContainer(Aspect.FIRE, 4), 4, "ignis refused");
        helper.assertValueEqual(jar.addToContainer(Aspect.WATER, 4), 0, "aqua accepted");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockPos absolute = helper.absolutePos(TABLE);
        for (Direction side : List.of(jar.facing, Direction.UP)) {
            helper.getBlockState(TABLE).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false));
        }

        helper.assertTrue(jar.aspectFilter == null, "label taken off");
        helper.assertItemEntityCountIs(ModItems.LABEL.get(), TABLE, 2.0, 1);
        helper.assertValueEqual(jar.amount, 0, "jar emptied");
        helper.succeed();
    }

    private static void jarItem(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 40);
        jar.aspectFilter = Aspect.FIRE;
        jar.blocked = true;
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(TABLE), helper.getLevel(), helper.absolutePos(TABLE), jar);
        helper.assertValueEqual(drops.size(), 2, "jar and brace");
        ItemStack item = drops.getFirst();
        helper.assertValueEqual(item.get(ModDataComponents.ASPECTS), new AspectList().add(Aspect.FIRE, 40), "essentia on the item");
        assertStack(helper, drops.get(1), ModItems.JAR_BRACE.get(), 1, "brace");

        // top the item up from an alembic, then place it again
        helper.setBlock(TABLE, ModBlocks.ALEMBIC.get());
        helper.getBlockEntity(TABLE, TileAlembic.class).addToContainer(Aspect.FIRE, 60);
        ServerPlayer player = player(helper);
        useFirst(helper, player, item, TABLE, Direction.UP);
        helper.setBlock(TABLE, ModBlocks.JAR_NORMAL.get());
        TileJarFillable placed = helper.getBlockEntity(TABLE, TileJarFillable.class);
        placed.applyComponentsFromItemStack(player.getMainHandItem());
        helper.assertValueEqual(placed.amount, 100, "essentia in the placed jar");
        helper.assertTrue(placed.aspect == Aspect.FIRE && placed.aspectFilter == Aspect.FIRE, "aspect and label of the placed jar");

        placed.takeFromContainer(Aspect.FIRE, 100);
        placed.aspectFilter = null;
        ItemStack empty = Block.getDrops(helper.getBlockState(TABLE), helper.getLevel(), helper.absolutePos(TABLE), placed).getFirst();
        helper.assertTrue(ItemStack.isSameItemSameComponents(empty, new ItemStack(ModBlocks.JAR_NORMAL.get())), "empty jars stack with new ones");
        helper.succeed();
    }

    // ------------------------------------------------------------------ tubes

    /** Puts a block down as a player would, facing {@code facing} when it has a choice, and joins the tubes. */
    private static <T extends BlockEntity> T device(GameTestHelper helper, BlockPos pos, Block block, Direction facing, Class<T> type) {
        BlockState state = block.defaultBlockState();
        helper.setBlock(pos, state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, facing) : state);
        T tile = helper.getBlockEntity(pos, type);
        if (tile instanceof TileTube tube) {
            tube.facing = facing;
            BlockTube.refresh(helper.getLevel(), helper.absolutePos(pos));
        }
        return tile;
    }

    private static TileTube tube(GameTestHelper helper, BlockPos pos, Block block) {
        return device(helper, pos, block, Direction.EAST, TileTube.class);
    }

    /** An alembic with ignis at TABLE + 2 up, essentia flows east from it into a jar under the last tube. */
    private static TileJarFillable tubeLine(GameTestHelper helper, Block first, Block second) {
        BlockPos start = TABLE.above(2);
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 0);
        helper.setBlock(TABLE, Blocks.AIR);
        helper.setBlock(start.offset(3, -1, 0), ModBlocks.JAR_NORMAL.get());
        jar = helper.getBlockEntity(start.offset(3, -1, 0), TileJarFillable.class);
        device(helper, start, ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class).addToContainer(Aspect.FIRE, 5);
        tube(helper, start.east(), first);
        tube(helper, start.east(2), second);
        tube(helper, start.east(3), ModBlocks.TUBE.get());
        return jar;
    }

    /** Ticks every block entity near the test. */
    private static void runDevices(GameTestHelper helper, int ticks) {
        ServerLevel level = helper.getLevel();
        List<BlockPos> devices = BlockPos.betweenClosedStream(helper.absolutePos(TABLE.offset(-2, -1, -2)), helper.absolutePos(TABLE.offset(8, 6, 8)))
                .filter(pos -> level.getBlockEntity(pos) != null).map(BlockPos::immutable).toList();
        for (int i = 0; i < ticks; i++) {
            for (BlockPos pos : devices) {
                tick(level, level.getBlockEntity(pos));
            }
        }
    }

    private static <T extends BlockEntity> void tick(ServerLevel level, T tile) {
        @SuppressWarnings("unchecked")
        BlockEntityTicker<T> ticker = (BlockEntityTicker<T>) tile.getBlockState().getTicker(level, tile.getType());
        if (ticker != null) {
            ticker.tick(level, tile.getBlockPos(), tile.getBlockState(), tile);
        }
    }

    private static void tubes(GameTestHelper helper) {
        TileJarFillable jar = tubeLine(helper, ModBlocks.TUBE.get(), ModBlocks.TUBE.get());
        BlockPos start = TABLE.above(2);
        helper.assertBlockProperty(start.east(), PipeBlock.WEST, true);
        helper.assertBlockProperty(start.east(), PipeBlock.EAST, true);
        helper.assertBlockProperty(start.east(), PipeBlock.UP, false);
        helper.assertBlockProperty(start.east(3), PipeBlock.DOWN, true);
        runDevices(helper, 40);
        // 32 of the jar, one less in every tube
        helper.assertValueEqual(helper.getBlockEntity(start.east(3), TileTube.class).getSuctionAmount(Direction.UP), 31, "suction by the jar");
        helper.assertValueEqual(helper.getBlockEntity(start.east(), TileTube.class).getSuctionAmount(Direction.UP), 29, "suction by the alembic");
        runDevices(helper, 160);
        helper.assertTrue(jar.aspect == Aspect.FIRE && jar.amount == 5, "jar: " + jar.amount + " " + jar.aspect);
        helper.assertValueEqual(helper.getBlockEntity(start, TileAlembic.class).amount, 0, "alembic");

        helper.setBlock(start.east(2), Blocks.AIR);
        helper.assertBlockProperty(start.east(), PipeBlock.EAST, false);
        helper.succeed();
    }

    private static void tubeValveAndFilter(GameTestHelper helper) {
        TileJarFillable jar = tubeLine(helper, ModBlocks.TUBE_VALVE.get(), ModBlocks.TUBE_FILTER.get());
        BlockPos start = TABLE.above(2);
        TileTubeValve valve = helper.getBlockEntity(start.east(), TileTubeValve.class);
        valve.facing = Direction.UP;
        BlockTube.refresh(helper.getLevel(), valve.getBlockPos());
        TileTubeFilter filter = helper.getBlockEntity(start.east(2), TileTubeFilter.class);
        filter.aspectFilter = Aspect.WATER;
        runDevices(helper, 200);
        helper.assertValueEqual(jar.amount, 0, "ignis through an aqua filter");

        helper.setBlock(start.east().north(), Blocks.REDSTONE_BLOCK);
        // the valve looks for redstone every 5 ticks only
        runDevices(helper, 10);
        filter.aspectFilter = Aspect.FIRE;
        runDevices(helper, 200);
        helper.assertFalse(valve.allowFlow, "redstone closes the valve");
        helper.assertValueEqual(jar.amount, 0, "ignis through a closed valve");
        helper.setBlock(start.east().north(), Blocks.AIR);
        runDevices(helper, 300);
        helper.assertTrue(valve.allowFlow, "the valve opens again");
        helper.assertValueEqual(jar.amount, 5, "ignis through an open valve");
        helper.succeed();
    }

    private static void tubeOnewayAndRestrict(GameTestHelper helper) {
        TileJarFillable jar = tubeLine(helper, ModBlocks.TUBE_RESTRICT.get(), ModBlocks.TUBE_ONEWAY.get());
        BlockPos start = TABLE.above(2);
        TileTube oneway = helper.getBlockEntity(start.east(2), TileTube.class);
        oneway.facing = Direction.WEST;
        runDevices(helper, 60);
        int against = helper.getBlockEntity(start.east(), TileTube.class).getSuctionAmount(Direction.UP);
        int amount = jar.amount;
        oneway.facing = Direction.EAST;
        runDevices(helper, 300);
        int along = helper.getBlockEntity(start.east(), TileTube.class).getSuctionAmount(Direction.UP);
        helper.assertTrue(against == 0 != (along == 0), "only one way: " + against + ", " + along);
        helper.assertValueEqual(Math.max(against, along), 15, "half of 30");
        helper.assertTrue(against == 0 ? amount == 0 && jar.amount == 5 : amount > 0, "jar: " + amount + ", " + jar.amount);
        helper.succeed();
    }

    private static void tubeBuffer(GameTestHelper helper) {
        BlockPos start = TABLE.above(2);
        device(helper, start, ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class).addToContainer(Aspect.FIRE, 30);
        TileTubeBuffer buffer = (TileTubeBuffer) tube(helper, start.east(), ModBlocks.TUBE_BUFFER.get());
        runDevices(helper, 20);
        helper.assertValueEqual(buffer.getSuctionAmount(Direction.WEST), 1, "suction alone");
        device(helper, start.east().above(), ModBlocks.BELLOWS.get(), Direction.DOWN, TileBellows.class);
        runDevices(helper, 100);
        helper.assertValueEqual(buffer.getSuctionAmount(Direction.WEST), 32, "suction with bellows");
        buffer.chokedSides[Direction.WEST.ordinal()] = 1;
        helper.assertValueEqual(buffer.getSuctionAmount(Direction.WEST), 1, "weak side");
        buffer.chokedSides[Direction.WEST.ordinal()] = 2;
        helper.assertValueEqual(buffer.getSuctionAmount(Direction.WEST), 0, "closed side");
        helper.assertValueEqual(buffer.aspects.getAmount(Aspect.FIRE), 10, "full buffer");
        helper.assertValueEqual(buffer.comparatorSignal(), 15, "comparator");
        helper.succeed();
    }

    private static void tubeClicks(GameTestHelper helper) {
        tubeLine(helper, ModBlocks.TUBE.get(), ModBlocks.TUBE.get());
        BlockPos start = TABLE.above(2);
        TileTube first = helper.getBlockEntity(start.east(), TileTube.class);
        TileTube second = helper.getBlockEntity(start.east(2), TileTube.class);
        ServerPlayer player = player(helper);
        // from the north, at the east arm of the first tube
        Vec3 eye = Vec3.atCenterOf(first.getBlockPos()).add(0.4, 0.0, -2.0);
        player.snapTo(eye.x, eye.y - player.getEyeHeight(), eye.z, 0.0F, 0.0F);
        helper.assertValueEqual(first.subHit(player), Direction.EAST.ordinal(), "part looked at");
        ItemStack caster = new ItemStack(ModItems.CASTER_BASIC.get());
        first.onCasterRightClick(helper.getLevel(), caster, player, first.getBlockPos(), Direction.NORTH, InteractionHand.MAIN_HAND);
        helper.assertFalse(first.openSides[Direction.EAST.ordinal()] || second.openSides[Direction.WEST.ordinal()], "both ends closed");
        helper.assertBlockProperty(start.east(), PipeBlock.EAST, false);
        helper.assertBlockProperty(start.east(2), PipeBlock.WEST, false);
        helper.assertValueEqual(first.subHit(player), Direction.EAST.ordinal(), "closed part can still be hit");
        first.onCasterRightClick(helper.getLevel(), caster, player, first.getBlockPos(), Direction.NORTH, InteractionHand.MAIN_HAND);
        helper.assertBlockProperty(start.east(), PipeBlock.EAST, true);

        CompoundTag saved = first.saveWithoutMetadata(helper.getLevel().registryAccess());
        first.openSides[0] = false;
        first.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(first.openSides[0], "sides are saved");
        helper.succeed();
    }

    private static void centrifuge(GameTestHelper helper) {
        // jar of a compound cannot give to a tube below, so an alembic beside the tube feeds it
        BlockPos start = TABLE.above();
        device(helper, start.west(), ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class).addToContainer(Aspect.METAL, 1);
        tube(helper, start, ModBlocks.TUBE.get());
        TileCentrifuge centrifuge = device(helper, start.above(), ModBlocks.CENTRIFUGE.get(), Direction.UP, TileCentrifuge.class);
        BlockTube.refresh(helper.getLevel(), helper.absolutePos(start));
        helper.assertBlockProperty(start, PipeBlock.UP, true);
        helper.setBlock(start.above().north(), Blocks.REDSTONE_BLOCK);
        runDevices(helper, 100);
        helper.assertValueEqual(centrifuge.getAspects().visSize(), 0, "stopped by redstone");
        helper.setBlock(start.above().north(), Blocks.AIR);
        runDevices(helper, 200);
        AspectList out = centrifuge.getAspects();
        helper.assertTrue(out.visSize() == 1 && (out.getAmount(Aspect.EARTH) == 1 || out.getAmount(Aspect.ORDER) == 1), "metallum gives " + out);
        helper.succeed();
    }

    private static void transfusers(GameTestHelper helper) {
        // an aspect of its own: jars that already hold it go first, also those of the tests around
        BlockPos start = TABLE.above();
        // alembic -> tube -> input ~~> jar
        device(helper, start, ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class).addToContainer(Aspect.PLANT, 3);
        tube(helper, start.east(), ModBlocks.TUBE.get());
        device(helper, start.east(2), ModBlocks.ESSENTIA_INPUT.get(), Direction.EAST, TileEssentiaTransfuser.class);
        BlockTube.refresh(helper.getLevel(), helper.absolutePos(start.east()));
        helper.setBlock(start.east(6), ModBlocks.JAR_NORMAL.get());
        TileJarFillable jar = helper.getBlockEntity(start.east(6), TileJarFillable.class);
        runDevices(helper, 200);
        helper.assertValueEqual(jar.amount, 3, "jar filled through the air");

        // the same jar ~~> output -> tube -> labelled jar
        helper.setBlock(start.east(2), Blocks.AIR);
        device(helper, start.east(6).south(3), ModBlocks.ESSENTIA_OUTPUT.get(), Direction.NORTH, TileEssentiaTransfuser.class);
        tube(helper, start.east(6).south(4), ModBlocks.TUBE.get());
        helper.setBlock(start.east(6).south(4).below(), ModBlocks.JAR_NORMAL.get());
        BlockTube.refresh(helper.getLevel(), helper.absolutePos(start.east(6).south(4)));
        TileJarFillable target = helper.getBlockEntity(start.east(6).south(4).below(), TileJarFillable.class);
        target.aspectFilter = Aspect.PLANT;
        runDevices(helper, 200);
        helper.assertTrue(jar.amount == 0 && target.amount == 3, "jars: " + jar.amount + ", " + target.amount);
        helper.succeed();
    }

    private static void smelterAttachments(GameTestHelper helper) {
        BlockPos pos = TABLE.above();
        helper.setBlock(pos, ModBlocks.SMELTER_BASIC.get()); // faces north
        TileSmelter smelter = helper.getBlockEntity(pos, TileSmelter.class);
        helper.setBlock(pos.east(), ModBlocks.SMELTER_AUX.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        helper.setBlock(pos.east().above(), ModBlocks.ALEMBIC.get());
        TileAlembic alembic = helper.getBlockEntity(pos.east().above(), TileAlembic.class);
        smelter.aspects.add(Aspect.FIRE, 3);
        runDevices(helper, 100);
        helper.assertValueEqual(alembic.amount, 3, "alembic above the slurry pump");
        helper.assertValueEqual(smelter.aspects.visSize(), 0, "left in the smelter");

        // the wrong way round it does nothing
        helper.setBlock(pos.east(), ModBlocks.SMELTER_AUX.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        smelter.aspects.add(Aspect.FIRE, 1);
        runDevices(helper, 100);
        helper.assertValueEqual(alembic.amount, 3, "pump that does not face the smelter");
        smelter.aspects.remove(Aspect.FIRE, 1);

        // 1 - 0.125 of the time for each of the bellows
        int plain = smeltTime(helper, smelter);
        device(helper, pos.west(), ModBlocks.BELLOWS.get(), Direction.EAST, TileBellows.class);
        int blown = smeltTime(helper, smelter);
        helper.assertTrue(Math.abs(blown - plain * 0.875F) <= 1.0F, "smelting takes " + plain + ", with bellows " + blown);
        helper.succeed();
    }

    /** Ticks until the smelter has eaten an iron ingot. */
    private static int smeltTime(GameTestHelper helper, TileSmelter smelter) {
        smelter.aspects = new AspectList();
        smelter.setItem(0, new ItemStack(Items.IRON_INGOT));
        smelter.setItem(1, new ItemStack(Items.COAL));
        for (int i = 1; i < 1000; i++) {
            tick(helper.getLevel(), smelter);
            if (smelter.getItem(0).isEmpty()) {
                return i;
            }
        }
        throw helper.assertionException("the smelter does not smelt");
    }

    private static void bellowsFurnace(GameTestHelper helper) {
        BlockPos pos = TABLE.above();
        int[] cooked = new int[2];
        for (int i = 0; i < 2; i++) {
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos, Blocks.FURNACE);
            FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
            furnace.setItem(1, new ItemStack(Items.COAL, 64));
            runDevices(helper, 1210);
            cooked[i] = furnace.getItem(2).getCount();
            furnace.clearContent();
            device(helper, pos.west(), ModBlocks.BELLOWS.get(), Direction.EAST, TileBellows.class);
        }
        helper.assertValueEqual(cooked[0], 6, "ingots without bellows");
        helper.assertValueEqual(cooked[1], 9, "ingots with bellows");
        helper.succeed();
    }

    private static void thaumatorium(GameTestHelper helper) {
        BlockPos base = TABLE.above(2);
        ServerPlayer player = player(helper);
        helper.setBlock(TABLE, Blocks.MAGMA_BLOCK);
        helper.setBlock(base.below(), ModBlocks.CRUCIBLE.get());
        helper.setBlock(base, ModBlocks.METAL_ALCHEMICAL.get());
        helper.setBlock(base.above(), ModBlocks.METAL_ALCHEMICAL.get());
        useFirst(helper, player, new ItemStack(ModItems.SALIS_MUNDUS.get()), base, Direction.NORTH);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertBlockProperty(base, BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            helper.assertBlockProperty(base.above(), BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        }).thenExecute(() -> brew(helper, base, player)).thenSucceed();
    }

    private static void brew(GameTestHelper helper, BlockPos base, ServerPlayer player) {
        TileThaumatorium tile = helper.getBlockEntity(base, TileThaumatorium.class);
        TileAlembic energy = device(helper, base.east(), ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class);
        TileAlembic fire = device(helper, base.above().west(), ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class);
        TileAlembic entropy = device(helper, base.south(), ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class);
        energy.addToContainer(Aspect.ENERGY, 25);
        fire.addToContainer(Aspect.FIRE, 10);
        entropy.addToContainer(Aspect.ENTROPY, 5);
        helper.setBlock(base.north(), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(base.north(), ChestBlockEntity.class);
        helper.getBlockEntity(base.above(), TileThaumatoriumTop.class).setTheItem(new ItemStack(Items.COAL, 3));
        assertStack(helper, tile.getTheItem(), Items.COAL, 3, "put in at the top");

        ResourceKey<Recipe<?>> alumentum = recipeKey("alumentum");
        tile.toggleOrder(alumentum, novice(helper));
        tile.toggleOrder(recipeKey("nitor"), player);
        helper.assertTrue(tile.orders.isEmpty(), "neither unknown recipes nor those of other items");
        List<RecipeHolder<CrucibleRecipe>> choices = tile.choices(
                helper.getLevel().recipeAccess().recipeMap().byType(ModRecipes.CRUCIBLE_TYPE.get()), player);
        helper.assertTrue(choices.stream().anyMatch(choice -> choice.id().equals(alumentum)), "alumentum is offered for coal");
        tile.toggleOrder(alumentum, player);
        helper.assertValueEqual(tile.orders.size(), 1, "chosen recipes");

        runDevices(helper, 200);
        assertStack(helper, chest.getItem(0), ModItems.ALUMENTUM.get(), 1, "goes into the chest");
        assertStack(helper, tile.getTheItem(), Items.COAL, 2, "one is used up");
        // by name: the next potentia has to wait for ignis
        helper.assertValueEqual(energy.amount, 15, "potentia left");
        helper.assertValueEqual(tile.essentia.visSize(), 0, "nothing for the next one yet");
        helper.assertTrue(fire.amount == 0 && entropy.amount == 0, "ignis and perditio are used up");
        helper.assertTrue(tile.getSuctionType(Direction.EAST) == Aspect.FIRE && tile.getSuctionAmount(Direction.EAST) == 128, "pulls ignis");

        helper.setBlock(base.above(2), Blocks.REDSTONE_BLOCK);
        fire.addToContainer(Aspect.FIRE, 10);
        runDevices(helper, 100);
        helper.assertValueEqual(fire.amount, 10, "stopped by redstone");
        helper.setBlock(base.above(2), Blocks.AIR);

        BlockPos box = base.above().east();
        helper.setBlock(box, ModBlocks.BRAIN_BOX.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        runDevices(helper, 41);
        helper.assertValueEqual(tile.maxRecipes, 3, "recipes with a mnemonic matrix");
        CompoundTag saved = tile.saveWithoutMetadata(helper.getLevel().registryAccess());
        tile.orders.clear();
        tile.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(tile.isOrdered(alumentum) && tile.getTheItem().getCount() == 2, "saved");

        helper.setBlock(base.below(), Blocks.AIR);
        helper.assertBlockPresent(ModBlocks.METAL_ALCHEMICAL.get(), base);
        helper.assertBlockPresent(ModBlocks.METAL_ALCHEMICAL.get(), base.above());
        helper.assertBlockPresent(Blocks.AIR, box);
        helper.assertValueEqual(countItems(helper, base, Items.COAL), 2, "coal falls out");
    }

    private static ResourceKey<Recipe<?>> recipeKey(String name) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, name));
    }

    private static int countItems(GameTestHelper helper, BlockPos pos, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1.5)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** A mirror that lies on a block of stone. */
    private static <T extends TileMirrorBase> T mirror(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
        helper.setBlock(pos.below(), Blocks.STONE);
        return device(helper, pos, block, Direction.UP, type);
    }

    private static void mirrors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos here = TABLE.above();
        BlockPos there = here.east(5);
        TileMirror first = mirror(helper, here, ModBlocks.MIRROR.get(), TileMirror.class);
        helper.setBlock(there.below(), Blocks.STONE);

        // clicked with another mirror that one leads here, and so does this one once it hangs
        useFirst(helper, player, new ItemStack(ModBlocks.MIRROR.get(), 2), here, Direction.UP);
        assertStack(helper, player.getMainHandItem(), ModBlocks.MIRROR.asItem(), 1, "one of two is linked");
        ItemStack linked = player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.has(ModDataComponents.MIRROR_LINK)).findFirst().orElseThrow();
        BlockPos stone = helper.absolutePos(there.below());
        linked.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, linked,
                new BlockHitResult(Vec3.atCenterOf(stone).add(0.0, 0.5, 0.0), Direction.UP, stone, false)));
        TileMirror second = helper.getBlockEntity(there, TileMirror.class);
        helper.assertTrue(first.isLinkValid() && second.isLinkValid(), "both are linked");
        useFirst(helper, player, new ItemStack(ModBlocks.MIRROR.get()), here, Direction.UP);
        assertStack(helper, player.getMainHandItem(), ModBlocks.MIRROR.asItem(), 1, "no third mirror");
        helper.assertFalse(player.getMainHandItem().has(ModDataComponents.MIRROR_LINK), "no third link");

        Vec3 glass = Vec3.atCenterOf(first.getBlockPos());
        ItemEntity thrown = new ItemEntity(level, glass.x, glass.y, glass.z, new ItemStack(Items.DIAMOND, 3));
        first.transport(thrown);
        helper.assertTrue(thrown.isRemoved(), "swallowed");
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(first.itemHandler.insert(ItemResource.of(Items.EMERALD), 7, transaction), 7, "offered");
        }
        try (Transaction transaction = Transaction.openRoot()) {
            first.itemHandler.insert(ItemResource.of(Items.EMERALD), 5, transaction);
            transaction.commit();
        }
        runDevices(helper, 20);
        helper.assertValueEqual(countItems(helper, there, Items.DIAMOND) + countItems(helper, there, Items.EMERALD), 0, "not at once");
        runDevices(helper, 20);
        helper.assertValueEqual(countItems(helper, there, Items.DIAMOND), 3, "diamonds thrown in");
        helper.assertValueEqual(countItems(helper, there, Items.EMERALD), 5, "emeralds piped in");
        helper.assertValueEqual(countItems(helper, here, Items.EMERALD), 0, "nothing comes back");

        ItemStack drop = Block.getDrops(second.getBlockState(), level, second.getBlockPos(), second).getFirst();
        helper.assertValueEqual(drop.get(ModDataComponents.MIRROR_LINK), GlobalPos.of(level.dimension(), first.getBlockPos()), "the item keeps the link");
        helper.setBlock(there, Blocks.AIR);
        helper.assertFalse(first.linked, "the other end is gone");
        helper.setBlock(here.below(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, here);
        helper.succeed();
    }

    private static void handMirror(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = TABLE.above();
        TileMirror mirror = mirror(helper, pos, ModBlocks.MIRROR.get(), TileMirror.class);
        useFirst(helper, player, new ItemStack(ModItems.HAND_MIRROR.get()), pos, Direction.UP);
        ItemStack hand = player.getMainHandItem();
        helper.assertValueEqual(hand.get(ModDataComponents.MIRROR_LINK).pos(), mirror.getBlockPos(), "link");

        ContainerHandMirror menu = new ContainerHandMirror(1, player.getInventory(), hand);
        menu.getSlot(0).set(new ItemStack(Items.GOLD_INGOT, 4));
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "gone through the glass");
        player.getInventory().setItem(20, new ItemStack(Items.GOLD_INGOT, 2));
        menu.quickMoveStack(player, 12);
        helper.assertTrue(player.getInventory().getItem(20).isEmpty(), "shift click");
        runDevices(helper, 40);
        helper.assertValueEqual(countItems(helper, pos, Items.GOLD_INGOT), 6, "gold out of the mirror");

        helper.setBlock(pos, Blocks.AIR);
        menu.getSlot(0).set(new ItemStack(Items.GOLD_INGOT, 4));
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 4, "stays without a mirror");
        helper.assertFalse(hand.has(ModDataComponents.MIRROR_LINK), "the link is broken");
        helper.succeed();
    }

    private static void essentiaMirror(GameTestHelper helper) {
        BlockPos here = TABLE.above();
        BlockPos there = here.above(30);
        TileMirrorEssentia first = mirror(helper, here, ModBlocks.MIRROR_ESSENTIA.get(), TileMirrorEssentia.class);
        TileMirrorEssentia second = mirror(helper, there, ModBlocks.MIRROR_ESSENTIA.get(), TileMirrorEssentia.class);
        second.link = GlobalPos.of(helper.getLevel().dimension(), first.getBlockPos());
        second.restoreLink();
        helper.assertTrue(first.isLinkValid(), "linked");
        helper.setBlock(there.above(2), ModBlocks.JAR_NORMAL.get());
        TileJarFillable jar = helper.getBlockEntity(there.above(2), TileJarFillable.class);
        jar.addToContainer(Aspect.EXCHANGE, 10);

        TilePedestal device = pedestalAt(helper, helper.absolutePos(here.east(2)), ItemStack.EMPTY);
        helper.assertTrue(EssentiaHandler.drainEssentia(device, Aspect.EXCHANGE, null, 8, 5), "drawn through the mirrors");
        helper.assertValueEqual(jar.amount, 9, "taken from the jar");
        helper.assertTrue(EssentiaHandler.findEssentia(device, Aspect.EXCHANGE, null, 8, false), "seen through the mirrors");
        helper.assertFalse(EssentiaHandler.findEssentia(device, Aspect.EXCHANGE, null, 8, true), "not without them");
        helper.assertValueEqual(first.addToContainer(Aspect.EXCHANGE, 1), 0, "taken in");
        helper.assertValueEqual(jar.amount, 10, "put into the jar");
        helper.setBlock(there, Blocks.AIR);
        helper.assertFalse(first.takeFromContainer(Aspect.EXCHANGE, 1), "nothing without the other mirror");
        helper.succeed();
    }

    private static void brainJar(GameTestHelper helper) {
        BlockPos pos = TABLE.above();
        TileJarBrain jar = device(helper, pos, ModBlocks.JAR_BRAIN.get(), Direction.UP, TileJarBrain.class);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(pos);
        for (int i = 0; i < 2; i++) { // equal orbs, which the game may merge
            level.addFreshEntity(new ExperienceOrb(level, at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, 7));
        }
        runDevices(helper, 1);
        helper.assertValueEqual(jar.xp, 14, "experience eaten");
        helper.assertValueEqual(helper.getBlockState(pos).getEnchantPowerBonus(level, at), 5.0F, "enchanting power");

        ItemStack item = Block.getDrops(helper.getBlockState(pos), level, at, jar).getFirst();
        helper.assertValueEqual(item.get(ModDataComponents.BRAIN_XP), 14, "experience on the item");
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, ModBlocks.JAR_BRAIN.get());
        TileJarBrain placed = helper.getBlockEntity(pos, TileJarBrain.class);
        placed.applyComponentsFromItemStack(item);
        helper.assertValueEqual(placed.xp, 14, "experience in the placed jar");

        placed.xp = 2000;
        helper.assertValueEqual(placed.comparatorSignal(), 15, "comparator");
        int released = 0;
        for (int i = 0; i < 20; i++) {
            released += placed.release();
        }
        helper.assertTrue(released > 0 && placed.xp == 2000 - released, "released " + released + ", left " + placed.xp);

        ServerPlayer player = player(helper);
        int warp = ThaumcraftCapabilities.getWarp(player).get(WarpType.NORMAL);
        EventHooks.firePlayerCraftingEvent(player, new ItemStack(ModBlocks.JAR_BRAIN.get()), new SimpleContainer(1));
        helper.assertValueEqual(ThaumcraftCapabilities.getWarp(player).get(WarpType.NORMAL), warp + 1, "warp for making it");
        helper.succeed();
    }

    private static void voidJar(GameTestHelper helper) {
        helper.assertValueEqual(placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 245).addToContainer(Aspect.FIRE, 10), 5, "left over from a warded jar");
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_VOID.get(), Aspect.FIRE, 245);
        helper.assertValueEqual(jar.addToContainer(Aspect.FIRE, 10), 0, "left over from a void jar");
        helper.assertValueEqual(jar.amount, 250, "void jar");
        helper.assertValueEqual(jar.addToContainer(Aspect.WATER, 10), 10, "another aspect is still refused");
        helper.succeed();
    }

    private static void voidJarRecipe(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        ItemStack jar = new ItemStack(ModBlocks.JAR_NORMAL.get());
        jar.set(ModDataComponents.ASPECTS, new AspectList().add(Aspect.FIRE, 40));
        tile.inventoryCraft.setItem(4, jar);
        setCrystals(tile, Aspect.ENTROPY, 1);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), ModBlocks.JAR_VOID.get().asItem(), 1, "crafted");
        helper.assertValueEqual(menu.getCarried().get(ModDataComponents.ASPECTS), new AspectList().add(Aspect.FIRE, 40), "contents");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(grid.length, 1, List.of(grid));
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void labelRecipes(GameTestHelper helper) {
        ItemStack label = new ItemStack(ModItems.LABEL.get());
        ItemStack marked = craft(helper, ModItems.PHIAL.get().makeStack(Aspect.FIRE), label);
        assertStack(helper, marked, ModItems.LABEL.get(), 1, "marked label");
        helper.assertTrue(marked.has(ModDataComponents.ASPECTS) && marked.get(ModDataComponents.ASPECTS).getAmount(Aspect.FIRE) > 0, "marked with ignis");
        helper.assertTrue(craft(helper, new ItemStack(ModItems.PHIAL.get()), label).isEmpty(), "an empty phial marks nothing");
        helper.assertTrue(ItemStack.matches(craft(helper, marked), label), "marked label wiped clean");
        assertStack(helper, craft(helper, new ItemStack(Items.RED_DYE), new ItemStack(ModBlocks.NITOR.get(DyeColor.YELLOW).get())),
                ModBlocks.NITOR.get(DyeColor.RED).get().asItem(), 1, "dyed nitor");
        helper.succeed();
    }

    private static void alumentum(GameTestHelper helper) {
        BlockPos glass = TABLE.above(2);
        helper.setBlock(glass, Blocks.GLASS);
        Vec3 from = Vec3.atCenterOf(helper.absolutePos(glass)).add(0.0, 2.0, 0.0);
        EntityAlumentum alumentum = new EntityAlumentum(helper.getLevel(), from.x, from.y, from.z);
        alumentum.shoot(0.0, -1.0, 0.0, 1.5F, 0.0F);
        helper.assertTrue(Math.abs(alumentum.getDeltaMovement().length() - 0.75) < 0.01, "speed " + alumentum.getDeltaMovement());
        helper.getLevel().addFreshEntity(alumentum);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.GLASS, glass);
            helper.assertTrue(alumentum.isRemoved(), "alumentum used up");
        });
    }

    private static void nitor(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.NITOR.get(DyeColor.BLUE).get());
        helper.setBlock(TABLE.above(), ModBlocks.CRUCIBLE.get());
        TileCrucible crucible = helper.getBlockEntity(TABLE.above(), TileCrucible.class);
        crucible.setWater(TileCrucible.CAPACITY);
        helper.succeedWhen(() -> helper.assertTrue(crucible.heat > 5, "crucible heat " + crucible.heat));
    }

    // ---------------------------------------------------------------- survival start

    private static void salisMundusRecipe(GameTestHelper helper) {
        ItemStack bowl = new ItemStack(Items.BOWL);
        ItemStack flint = new ItemStack(Items.FLINT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack aer = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.AIR);
        ItemStack ignis = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FIRE);
        ItemStack vitium = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FLUX);
        assertStack(helper, craft(helper, vitium, bowl, aer, redstone, ignis, flint), ModItems.SALIS_MUNDUS.get(), 1, "salis mundus");
        helper.assertTrue(craft(helper, aer, bowl, aer, redstone, ignis, flint).isEmpty(), "two crystals of one aspect");
        helper.assertTrue(craft(helper, aer, bowl, redstone, ignis, flint).isEmpty(), "two crystals only");
        helper.assertTrue(craft(helper, vitium, bowl, aer, redstone, ignis, new ItemStack(Items.STICK)).isEmpty(), "stick for flint");
        helper.assertTrue(craft(helper, vitium, bowl, aer, redstone, ignis, flint, new ItemStack(Items.STICK)).isEmpty(), "extra stick");

        CraftingInput input = CraftingInput.of(3, 2, List.of(vitium, bowl, aer, redstone, ignis, flint.copyWithCount(5)));
        List<ItemStack> left = RecipeMagicDust.INSTANCE.getRemainingItems(input);
        for (int slot = 0; slot < 6; slot++) {
            ItemStack expected = slot == 1 ? bowl : slot == 5 ? flint : ItemStack.EMPTY;
            helper.assertTrue(ItemStack.matches(left.get(slot), expected), "left in slot " + slot + ": " + left.get(slot));
        }
        helper.succeed();
    }

    private static void crystalDrops(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TABLE);
        for (var entry : ModBlocks.BLOCKS.getEntries()) {
            if (!(entry.get() instanceof BlockCrystal crystal)) continue;
            for (int size = 0; size < 4; size++) {
                List<ItemStack> drops = Block.getDrops(crystal.defaultBlockState().setValue(BlockCrystal.SIZE, size), helper.getLevel(), pos, null);
                helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst(),
                        ModItems.CRYSTAL_ESSENCE.get().makeStack(crystal.aspect).copyWithCount(size + 1)), entry.getId() + " size " + size + ": " + drops);
            }
        }
        helper.succeed();
    }

    private static void randomTicks(GameTestHelper helper, BlockPos relative, int count) {
        BlockPos pos = helper.absolutePos(relative);
        for (int i = 0; i < count; i++) {
            helper.getLevel().getBlockState(pos).randomTick(helper.getLevel(), pos, helper.getLevel().getRandom());
        }
    }

    private static void crystalGrowth(GameTestHelper helper) {
        // above the barrier cage of the test, which would leave no room to spread
        BlockPos crystal = TABLE.above(5);
        BlockPos pos = helper.absolutePos(crystal);
        BlockCrystal ignis = ModBlocks.CRYSTAL_IGNIS.get();
        helper.setBlock(crystal.below(), Blocks.STONE);
        // no vis: every lost spike feeds 10 vis back, until the aura is above 10
        setVis(helper, 0);
        helper.setBlock(crystal, ignis.stateFor(helper.getLevel(), pos, 3, 1));
        randomTicks(helper, crystal, 200);
        helper.assertBlockProperty(crystal, BlockCrystal.SIZE, 1);
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), pos), 20.0F, "vis fed back");
        // the last spike stays when it is alone
        setVis(helper, 0);
        helper.setBlock(crystal, ignis.stateFor(helper.getLevel(), pos, 0, 1));
        randomTicks(helper, crystal, 200);
        helper.assertBlockPresent(ignis, crystal);
        // rich aura: grows and spreads down to 10 above the base, 10 vis per spike
        float rich = AuraHelper.getAuraBase(helper.getLevel(), pos) + 55.0F;
        setVis(helper, rich);
        randomTicks(helper, crystal, 20_000);
        int spikes = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState state = helper.getLevel().getBlockState(p);
            if (state.is(ignis)) {
                spikes += state.getValue(BlockCrystal.SIZE) + 1;
                helper.assertTrue(state.canSurvive(helper.getLevel(), p), "crystal without rock at " + p);
                helper.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
        helper.assertValueEqual(spikes, 6, "spikes after 5 growths");
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), pos), rich - 50.0F, "vis paid");
        helper.setBlock(crystal.below(), Blocks.AIR);
        helper.succeed();
    }

    /** Fills the chunk above the test with pillars of the block, room for crystals between them; returns its lowest corner. */
    private static BlockPos pillars(GameTestHelper helper, Block block) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = ChunkPos.containing(helper.absolutePos(TABLE)).getWorldPosition().atY(level.getMinY());
        int top = helper.absolutePos(TABLE).getY() + 40;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                // a roof over everything: the height of a column limits where crystals are tried
                int bottom = x % 2 == 0 && z % 2 == 0 ? helper.absolutePos(TABLE).getY() + 4 : top;
                for (int y = bottom; y <= top; y++) {
                    level.setBlock(new BlockPos(corner.getX() + x, y, corner.getZ() + z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        return corner;
    }

    /** Fills the chunk above the test with stone pillars, runs the feature there and clears it again. */
    private static void crystalFeature(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = pillars(helper, Blocks.STONE);
        ConfiguredFeature<?, ?> feature = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "crystals"))).value();
        int most = 0;
        String error = null;
        for (int run = 0; run < 10; run++) {
            feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), corner);
            int spikes = 0;
            for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(15, 110, 15))) {
                BlockState state = level.getBlockState(p);
                if (!(state.getBlock() instanceof BlockCrystal)) continue;
                spikes += state.getValue(BlockCrystal.SIZE);
                if (!state.canSurvive(level, p) || state != Block.updateFromNeighbourShapes(state, level, p)) error = state + " at " + p;
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            most = Math.max(most, spikes);
        }
        pillars(helper, Blocks.AIR);
        helper.assertTrue(error == null, "badly attached crystal " + error);
        // the chunk limit is checked after a cluster of up to 27 * 3
        helper.assertTrue(most > 0 && most <= 64 + 81, "spikes in a chunk: " + most);
        helper.succeed();
    }

    private static void biomeFeatures(GameTestHelper helper) {
        assertFeatures(helper, Biomes.PLAINS, "crystals", "ore_amber", "ore_cinnabar", "ore_quartz", "surface", "vegetation");
        assertFeatures(helper, Biomes.END_HIGHLANDS, "crystals", "ore_amber", "ore_cinnabar", "ore_quartz", "surface", "vegetation");
        assertFeatures(helper, Biomes.NETHER_WASTES, "crystals_nether", "surface");
        helper.succeed();
    }

    private static void assertFeatures(GameTestHelper helper, ResourceKey<Biome> biome, String... expected) {
        List<String> found = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
                .getGenerationSettings().features().stream().flatMap(step -> step.stream())
                .map(feature -> feature.unwrapKey().orElseThrow().identifier())
                .filter(id -> id.getNamespace().equals(Thaumcraft.MODID)).map(Identifier::getPath).sorted().toList();
        helper.assertValueEqual(found, List.of(expected), "features of " + biome.identifier());
    }

    // ------------------------------------------------------------------ trees and plants

    /** High above the test, out of its barrier cage: 17x17 of soil in cleared air. */
    private static BlockPos meadow(GameTestHelper helper, Block soil) {
        return meadow(helper, helper.absolutePos(TABLE.above(20)), soil);
    }

    private static BlockPos meadow(GameTestHelper helper, BlockPos pos, Block soil) {
        clearMeadow(helper, pos);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 8))) {
            helper.getLevel().setBlock(p, soil.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return pos;
    }

    private static Iterable<BlockPos> meadowBlocks(BlockPos pos) {
        return BlockPos.betweenClosed(pos.offset(-18, -2, -18), pos.offset(18, 45, 18));
    }

    private static void clearMeadow(GameTestHelper helper, BlockPos pos) {
        for (BlockPos p : meadowBlocks(pos)) {
            if (!helper.getLevel().getBlockState(p).isAir()) {
                helper.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static int count(GameTestHelper helper, BlockPos pos, Block block) {
        int count = 0;
        for (BlockPos p : meadowBlocks(pos)) {
            count += helper.getLevel().getBlockState(p).is(block) ? 1 : 0;
        }
        return count;
    }

    private static void placeSapling(GameTestHelper helper, BlockPos pos, Block sapling) {
        helper.getLevel().setBlock(pos, sapling.defaultBlockState().setValue(SaplingBlock.STAGE, 1), Block.UPDATE_CLIENTS);
    }

    private static void growSapling(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getLevel().getBlockState(pos);
        ((SaplingBlock) state.getBlock()).advanceTree(helper.getLevel(), pos, state, helper.getLevel().getRandom());
    }

    /**
     * Every leaf knows its distance to the trunk, and few are so far that they fall: mostly under 2 %, but as in 1.12
     * a low cluster gets no branch, which has been seen to cost a greatwood 12 %.
     */
    private static void assertLeavesHold(GameTestHelper helper, BlockPos pos, Block leaf, Block log) {
        int leaves = 0;
        int falling = 0;
        for (BlockPos p : meadowBlocks(pos)) {
            BlockState state = helper.getLevel().getBlockState(p);
            if (!state.is(leaf)) continue;
            int expected = LeavesBlock.DECAY_DISTANCE;
            for (Direction direction : Direction.values()) {
                BlockState next = helper.getLevel().getBlockState(p.relative(direction));
                expected = Math.min(expected, next.is(log) ? 1 : next.is(leaf) ? next.getValue(LeavesBlock.DISTANCE) + 1 : 7);
            }
            helper.assertValueEqual(state.getValue(LeavesBlock.DISTANCE), expected, "leaf distance at " + p.subtract(pos));
            leaves++;
            falling += expected == LeavesBlock.DECAY_DISTANCE ? 1 : 0;
        }
        Thaumcraft.LOGGER.info("{}: {} logs, {} leaves, {} falling", leaf, count(helper, pos, log), leaves, falling);
        helper.assertTrue(leaves > 80 && falling * 4 < leaves, falling + " of " + leaves + " leaves fall");
    }

    private static void greatwood(GameTestHelper helper) {
        Block sapling = ModBlocks.SAPLING_GREATWOOD.get();
        Block log = ModBlocks.LOG_GREATWOOD.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
        placeSapling(helper, pos, sapling);
        growSapling(helper, pos);
        helper.assertTrue(level.getBlockState(pos).is(sapling), "a single greatwood sapling must not grow");

        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            for (int i = 0; i < 4; i++) {
                placeSapling(helper, pos.offset(i & 1, 0, i >> 1), sapling);
            }
            growSapling(helper, pos.offset(1, 0, 1));
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(level.getBlockState(pos.offset(i & 1, 0, i >> 1)).is(log), "2x2 trunk");
            }
            assertLeavesHold(helper, pos, ModBlocks.LEAVES_GREATWOOD.get(), log);
            helper.assertValueEqual(count(helper, pos, Blocks.SPAWNER), 0, "spawners under a grown tree");
        }

        meadow(helper, Blocks.GRASS_BLOCK);
        helper.assertTrue(new WorldGenGreatwoodTrees(level, level.getRandom(), true).generate(pos), "natural greatwood");
        helper.assertTrue(level.getBlockState(pos.below()).is(Blocks.SPAWNER), "spider spawner");
        helper.assertTrue(level.getBlockEntity(pos.below(2)) instanceof ChestBlockEntity chest
                && chest.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON, "dungeon chest");
        helper.assertTrue(count(helper, pos, Blocks.COBWEB) > 0, "cobwebs");
        clearMeadow(helper, pos);
        helper.succeed();
    }

    private static void silverwood(GameTestHelper helper) {
        Block log = ModBlocks.LOG_SILVERWOOD.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            placeSapling(helper, pos, ModBlocks.SAPLING_SILVERWOOD.get());
            growSapling(helper, pos);
            helper.assertTrue(level.getBlockState(pos).is(log), "trunk");
            helper.assertTrue(level.getBlockState(pos.below()).is(Blocks.DIRT), "dirt under the trunk");
            helper.assertValueEqual(level.getBlockState(pos.east(2)).getValue(RotatedPillarBlock.AXIS), Direction.Axis.X, "root axis");
            assertLeavesHold(helper, pos, ModBlocks.LEAVES_SILVERWOOD.get(), log);
            helper.assertValueEqual(count(helper, pos, ModBlocks.SHIMMERLEAF.get()), 0, "flowers around a grown tree");
        }

        int flowers = 0;
        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            helper.assertTrue(new WorldGenSilverwoodTrees(level, level.getRandom(), true).generate(pos), "natural silverwood");
            flowers += count(helper, pos, ModBlocks.SHIMMERLEAF.get());
        }
        helper.assertTrue(flowers > 0, "shimmerleaves around natural trees");
        clearMeadow(helper, pos);
        helper.succeed();
    }

    private static void blockedTrees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (boolean soil : new boolean[] {false, true}) {
            BlockPos pos = meadow(helper, soil ? Blocks.GRASS_BLOCK : Blocks.STONE);
            if (soil) {
                level.setBlock(pos.offset(1, 4, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            helper.assertFalse(new WorldGenGreatwoodTrees(level, level.getRandom(), true).generate(pos), "greatwood, soil " + soil);
            helper.assertFalse(new WorldGenSilverwoodTrees(level, level.getRandom(), true).generate(pos), "silverwood, soil " + soil);
            helper.assertTrue(level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(soil ? Blocks.GRASS_BLOCK : Blocks.STONE),
                    "a tree that does not fit changes nothing");
            clearMeadow(helper, pos);
        }
        for (Block cover : new Block[] {Blocks.SHORT_GRASS, Blocks.LEAF_LITTER}) {
            BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
            level.setBlock(pos, cover.defaultBlockState(), Block.UPDATE_CLIENTS);
            helper.assertValueEqual(new WorldGenGreatwoodTrees(level, level.getRandom(), false).generate(pos),
                    cover == Blocks.LEAF_LITTER, "greatwood on " + cover);
            clearMeadow(helper, pos);
        }
        helper.succeed();
    }

    private static void silverwoodLeaves(GameTestHelper helper) {
        BlockState growing = ModBlocks.LEAVES_SILVERWOOD.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
        helper.assertTrue(growing.isRandomlyTicking(), "silverwood leaves tick");
        helper.assertFalse(growing.setValue(LeavesBlock.PERSISTENT, true).isRandomlyTicking(), "placed leaves do not");
        setVis(helper, 0);
        helper.setBlock(TABLE, growing);
        randomTicks(helper, TABLE, 100);
        float vis = AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE));
        helper.assertTrue(Math.abs(vis - 1.0F) < 0.001F, "vis from 100 ticks: " + vis);
        float full = AuraHelper.getAuraBase(helper.getLevel(), helper.absolutePos(TABLE)) + 1.0F;
        setVis(helper, full);
        randomTicks(helper, TABLE, 100);
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE)), full, "full aura");
        helper.succeed();
    }

    private static void plants(GameTestHelper helper) {
        Block[] soils = {Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SAND, Blocks.TERRACOTTA, Blocks.STONE};
        for (int i = 0; i < soils.length; i++) {
            helper.setBlock(TABLE, soils[i]);
            BlockPos above = helper.absolutePos(TABLE.above());
            boolean shimmerleaf = ModBlocks.SHIMMERLEAF.get().defaultBlockState().canSurvive(helper.getLevel(), above);
            boolean cinderpearl = ModBlocks.CINDERPEARL.get().defaultBlockState().canSurvive(helper.getLevel(), above);
            helper.assertValueEqual(shimmerleaf, i < 2, "shimmerleaf on " + soils[i]);
            helper.assertValueEqual(cinderpearl, i > 0 && i < 4, "cinderpearl on " + soils[i]);
            helper.assertTrue(ModBlocks.VISHROOM.get().defaultBlockState().canSurvive(helper.getLevel(), above), "vishroom on " + soils[i]);
        }
        assertStack(helper, craft(helper, new ItemStack(ModBlocks.SHIMMERLEAF.get())), ModItems.QUICKSILVER.get(), 1, "shimmerleaf");
        assertStack(helper, craft(helper, new ItemStack(ModBlocks.CINDERPEARL.get())), Items.BLAZE_POWDER, 1, "cinderpearl");
        helper.succeed();
    }

    // ------------------------------------------------------------------ infusion

    /** A finished altar high above the test, its central pedestal at the returned position. */
    private static BlockPos altar(GameTestHelper helper, Block pillar) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(TABLE.above(20));
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-9, -6, -9), centre.offset(9, 6, 9))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        }
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-9, -1, -9), centre.offset(9, -1, 9))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                level.setBlockAndUpdate(centre.offset(x, 0, z), pillar.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(centre, ModBlocks.PEDESTAL_ARCANE.get().defaultBlockState());
        level.setBlockAndUpdate(centre.above(2), ModBlocks.INFUSION_MATRIX.get().defaultBlockState());
        return centre;
    }

    private static TileInfusionMatrix matrix(GameTestHelper helper, BlockPos centre) {
        return (TileInfusionMatrix) helper.getLevel().getBlockEntity(centre.above(2));
    }

    private static TilePedestal pedestalAt(GameTestHelper helper, BlockPos pos, ItemStack item) {
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.PEDESTAL_ARCANE.get().defaultBlockState());
        TilePedestal pedestal = (TilePedestal) helper.getLevel().getBlockEntity(pos);
        pedestal.setTheItem(item);
        return pedestal;
    }

    private static TileJarFillable jarAt(GameTestHelper helper, BlockPos pos, Aspect aspect, int amount) {
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.JAR_NORMAL.get().defaultBlockState());
        TileJarFillable jar = (TileJarFillable) helper.getLevel().getBlockEntity(pos);
        jar.addToContainer(aspect, amount);
        return jar;
    }

    private static void run(GameTestHelper helper, TileInfusionMatrix tile, int ticks) {
        for (int i = 0; i < ticks; i++) {
            TileInfusionMatrix.tick(helper.getLevel(), tile.getBlockPos(), tile.getBlockState(), tile);
        }
    }

    private static void click(GameTestHelper helper, TileInfusionMatrix tile) {
        ServerPlayer player = player(helper);
        ItemStack caster = new ItemStack(ModItems.CASTER_BASIC.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, caster);
        caster.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(tile.getBlockPos()), Direction.UP, tile.getBlockPos(), false)));
    }

    /** An active altar with everything for a crystal cluster of the aspect. */
    private static TileInfusionMatrix startCrystal(GameTestHelper helper, BlockPos centre, Aspect aspect) {
        TileInfusionMatrix tile = matrix(helper, centre);
        ((TilePedestal) helper.getLevel().getBlockEntity(centre)).setTheItem(ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect));
        pedestalAt(helper, centre.offset(4, 0, 0), new ItemStack(Items.WHEAT_SEEDS));
        pedestalAt(helper, centre.offset(-4, 0, 0), new ItemStack(ModItems.SALIS_MUNDUS.get()));
        click(helper, tile);
        helper.assertTrue(tile.active && !tile.crafting, "the first click wakes the altar up");
        click(helper, tile);
        return tile;
    }

    private static void altarFromDust(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Block> stones = List.of(ModBlocks.STONE_ARCANE.get(), ModBlocks.STONE_ANCIENT.get(), ModBlocks.STONE_ELDRITCH_TILE.get());
        List<Block> pedestals = List.of(ModBlocks.PEDESTAL_ARCANE.get(), ModBlocks.PEDESTAL_ANCIENT.get(), ModBlocks.PEDESTAL_ELDRITCH.get());
        List<Block> pillars = List.of(ModBlocks.PILLAR_ARCANE.get(), ModBlocks.PILLAR_ANCIENT.get(), ModBlocks.PILLAR_ELDRITCH.get());
        BlockPos base = helper.absolutePos(TABLE.above(20));
        ServerPlayer player = player(helper);
        for (int i = 0; i < 3; i++) {
            BlockPos centre = base.offset(i * 6, 0, 0);
            level.setBlockAndUpdate(centre, pedestals.get(i).defaultBlockState());
            level.setBlockAndUpdate(centre.above(2), ModBlocks.INFUSION_MATRIX.get().defaultBlockState());
            BlockPos corner = centre.offset(1, 1, 1);
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    level.setBlockAndUpdate(centre.offset(x, 0, z), stones.get(i).defaultBlockState());
                    if (x != 1 || z != 1) {
                        level.setBlockAndUpdate(centre.offset(x, 1, z), stones.get(i).defaultBlockState());
                    }
                }
            }
            ItemStack dust = new ItemStack(ModItems.SALIS_MUNDUS.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, dust);
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(centre), Direction.UP, centre, false));
            dust.onItemUseFirst(context);
            helper.assertValueEqual(dust.getCount(), 2, "dust on an unfinished altar " + i);
            level.setBlockAndUpdate(corner, stones.get(i).defaultBlockState());
            dust.onItemUseFirst(context);
            helper.assertValueEqual(dust.getCount(), 1, "dust on altar " + i);
        }
        helper.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) {
                BlockPos centre = base.offset(i * 6, 0, 0);
                for (int x = -1; x <= 1; x += 2) {
                    for (int z = -1; z <= 1; z += 2) {
                        helper.assertTrue(level.getBlockState(centre.offset(x, 0, z)).is(pillars.get(i)), "pillar of altar " + i);
                        helper.assertTrue(level.getBlockState(centre.offset(x, 1, z)).isAir(), "nothing above the pillar of altar " + i);
                    }
                }
                helper.assertTrue(level.getBlockState(centre.offset(-1, 0, -1)).getValue(BlockPillar.FACING) == Direction.NORTH
                        && level.getBlockState(centre.offset(1, 0, 1)).getValue(BlockPillar.FACING) == Direction.SOUTH, "pillars face outwards");
                helper.assertTrue(matrix(helper, centre).validLocation(), "altar " + i + " works");
            }
        });
    }

    private static void infusion(GameTestHelper helper) {
        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        TileJarFillable far = jarAt(helper, centre.offset(8, 0, 0), Aspect.FIRE, 100);
        TileJarFillable near = jarAt(helper, centre.offset(5, 0, 5), Aspect.FIRE, 4);
        TileJarFillable closed = jarAt(helper, centre.offset(2, 0, 3), Aspect.FIRE, 50);
        closed.blocked = true;
        TileJarFillable crystal = jarAt(helper, centre.offset(-8, 0, 0), Aspect.CRYSTAL, 10);
        TileJarFillable trap = jarAt(helper, centre.offset(0, 0, 8), Aspect.TRAP, 6);
        TileInfusionMatrix tile = startCrystal(helper, centre, Aspect.FIRE);
        helper.assertTrue(tile.crafting, "crafting started");
        helper.assertValueEqual(tile.getAspects().visSize(), 25, "essentia of the recipe");
        // 25 points, 6 cycles for each of the two items and one to finish, 5 ticks each
        run(helper, tile, 5 * 37);
        helper.assertTrue(tile.crafting, "not done yet");
        run(helper, tile, 5);
        helper.assertFalse(tile.crafting, "done");
        assertStack(helper, ((TilePedestal) helper.getLevel().getBlockEntity(centre)).getTheItem(), ModBlocks.CRYSTAL_IGNIS.get().asItem(), 1, "result");
        for (int x = -4; x <= 4; x += 8) {
            helper.assertTrue(((TilePedestal) helper.getLevel().getBlockEntity(centre.offset(x, 0, 0))).isEmpty(), "component used up");
        }
        helper.assertValueEqual(near.amount, 0, "the nearest jar goes first");
        helper.assertValueEqual(far.amount, 94, "ignis");
        helper.assertValueEqual(closed.amount, 50, "closed jar");
        helper.assertValueEqual(crystal.amount, 0, "vitreus");
        helper.assertValueEqual(trap.amount, 1, "vinculum");
        helper.assertTrue(tile.active, "the altar stays awake");
        helper.succeed();
    }

    private static void assertClose(GameTestHelper helper, double value, double expected, String what) {
        helper.assertTrue(Math.abs(value - expected) < 1.0E-4, what + ": expected " + expected + ", got " + value);
    }

    private static TileInfusionMatrix look(GameTestHelper helper, BlockPos centre) {
        // a fresh block entity looks around in its first tick
        BlockState matrix = ModBlocks.INFUSION_MATRIX.get().defaultBlockState();
        helper.getLevel().removeBlock(centre.above(2), false);
        helper.getLevel().setBlockAndUpdate(centre.above(2), matrix);
        TileInfusionMatrix tile = matrix(helper, centre);
        run(helper, tile, 1);
        return tile;
    }

    private static void altarSurroundings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        TileInfusionMatrix tile = look(helper, centre);
        helper.assertTrue(tile.stabilityReplenish == 0.0F && tile.costMult == 1.0F && tile.cycleTime == 10, "plain altar");
        BlockState candle = ModBlocks.CANDLES.get(DyeColor.RED).get().defaultBlockState();
        level.setBlockAndUpdate(centre.offset(3, 0, 2), candle);
        assertClose(helper, look(helper, centre).stabilityReplenish, -0.1, "one candle");
        level.setBlockAndUpdate(centre.offset(-3, 0, -2), candle);
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.1, "pair of candles");
        level.setBlockAndUpdate(centre.offset(3, 0, -2), candle);
        level.setBlockAndUpdate(centre.offset(-3, 0, 2), candle);
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.175, "second pair of the same candles");
        level.setBlockAndUpdate(centre.offset(-3, 0, 2), ModBlocks.CANDLES.get(DyeColor.BLUE).get().defaultBlockState());
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.0, "candles of two colours");
        level.removeBlock(centre.offset(-3, 0, 2), false);
        level.removeBlock(centre.offset(3, 0, -2), false);
        level.setBlockAndUpdate(centre.offset(5, 0, 0), Blocks.SKELETON_SKULL.defaultBlockState());
        level.setBlockAndUpdate(centre.offset(-5, 0, 0), Blocks.CREEPER_HEAD.defaultBlockState());
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.2, "candles and two heads");
        pedestalAt(helper, centre.offset(0, 0, 4), new ItemStack(Items.STICK));
        TilePedestal opposite = pedestalAt(helper, centre.offset(0, 0, -4), ItemStack.EMPTY);
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.1, "one of two pedestals empty");
        opposite.setTheItem(new ItemStack(Items.STICK));
        assertClose(helper, look(helper, centre).stabilityReplenish, 0.2, "both pedestals full");

        centre = altar(helper, ModBlocks.PILLAR_ANCIENT.get());
        tile = look(helper, centre);
        assertClose(helper, tile.stabilityReplenish, -0.1, "ancient pillars");
        assertClose(helper, tile.costMult, 0.9, "cost with ancient pillars");
        level.setBlockAndUpdate(centre.offset(1, -1, 1), ModBlocks.MATRIX_SPEED.get().defaultBlockState());
        level.setBlockAndUpdate(centre.offset(-1, -1, 1), ModBlocks.MATRIX_COST.get().defaultBlockState());
        level.setBlockAndUpdate(centre.offset(-1, -1, -1), ModBlocks.MATRIX_COST.get().defaultBlockState());
        tile = look(helper, centre);
        assertClose(helper, tile.costMult, 0.87, "cost with matrix blocks");
        helper.assertValueEqual(tile.cycleTime, 10, "cycle with matrix blocks");
        centre = altar(helper, ModBlocks.PILLAR_ELDRITCH.get());
        tile = look(helper, centre);
        assertClose(helper, tile.stabilityReplenish, 0.2, "eldritch pillars");
        helper.assertValueEqual(tile.cycleTime, 7, "cycle with eldritch pillars");
        helper.succeed();
    }

    private static void infusionInstability(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        // no essentia at all: 3 x 0.25 stability lost per cycle
        TileInfusionMatrix tile = startCrystal(helper, centre, Aspect.FIRE);
        level.getRandom().setSeed(42); // an event of its own accord would give some stability back
        run(helper, tile, 5 * 20);
        helper.assertTrue(tile.crafting && tile.getAspects().visSize() == 25, "waits for essentia");
        assertClose(helper, tile.stability, -15.0, "stability without essentia");
        ((TilePedestal) level.getBlockEntity(centre)).setTheItem(ItemStack.EMPTY);
        run(helper, tile, 5);
        helper.assertTrue(!tile.crafting && tile.active, "stops without the central item");

        // every event, with a victim nearby
        float flux = AuraHelper.getFlux(level, centre.offset(4, 0, 0));
        for (int roll = 0; roll < 24; roll++) {
            pedestalAt(helper, centre.offset(4, 0, 0), new ItemStack(Items.STICK));
            pedestalAt(helper, centre.offset(-4, 0, 0), ItemStack.EMPTY);
            level.getEntitiesOfClass(Entity.class, new AABB(centre).inflate(12.0), e -> !(e instanceof Player)).forEach(Entity::discard);
            Cow cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
            cow.setPos(Vec3.atBottomCenterOf(centre.offset(0, 0, 6)));
            level.addFreshEntity(cow);
            run(helper, look(helper, centre), 1);
            matrix(helper, centre).instabilityEvent(level, roll);
            boolean eject = roll < 4 || roll >= 12 && roll < 18 || roll == 20 || roll == 21;
            helper.assertValueEqual(((TilePedestal) level.getBlockEntity(centre.offset(4, 0, 0))).isEmpty(), eject, "item thrown off by event " + roll);
            int sticks = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0), e -> e.getItem().is(Items.STICK)).size();
            helper.assertValueEqual(sticks, eject && roll != 17 ? 1 : 0, "stick on the floor after event " + roll);
            BlockPos spill = centre.offset(4, 1, 0);
            helper.assertValueEqual(level.getBlockState(spill).is(ModBlocks.FLUX_GOO), roll == 12 || roll == 13 || roll == 16, "flux goo after event " + roll);
            level.setBlockAndUpdate(spill, Blocks.AIR.defaultBlockState());
            boolean zap = roll >= 7 && roll < 12;
            helper.assertTrue(!zap || cow.getHealth() < cow.getMaxHealth(), "zapped by event " + roll);
            boolean harm = roll == 18 || roll == 19 || roll == 22;
            helper.assertValueEqual(cow.hasEffect(ModMobEffects.FLUX_TAINT) || cow.hasEffect(ModMobEffects.VIS_EXHAUST), harm, "effect of event " + roll);
            helper.assertTrue(level.getBlockState(centre.offset(4, 0, 0)).is(ModBlocks.PEDESTAL_ARCANE.get()), "no blocks destroyed by event " + roll);
        }
        helper.assertTrue(AuraHelper.getFlux(level, centre.offset(4, 0, 0)) >= flux + 3 * 5 - 1, "flux from the events");
        level.getEntitiesOfClass(Entity.class, new AABB(centre).inflate(12.0), e -> !(e instanceof Player)).forEach(Entity::discard);
        helper.succeed();
    }

    private static void infusionReload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        jarAt(helper, centre.offset(8, 0, 0), Aspect.FLUX, 100);
        jarAt(helper, centre.offset(-8, 0, 0), Aspect.CRYSTAL, 100);
        jarAt(helper, centre.offset(0, 0, 8), Aspect.TRAP, 100);
        TileInfusionMatrix tile = startCrystal(helper, centre, Aspect.FLUX);
        // in the middle of the first item
        run(helper, tile, 5 * 28);
        CompoundTag saved = tile.saveWithFullMetadata(level.registryAccess());
        level.removeBlock(tile.getBlockPos(), false);
        level.setBlockAndUpdate(tile.getBlockPos(), ModBlocks.INFUSION_MATRIX.get().defaultBlockState());
        level.setBlockEntity(BlockEntity.loadStatic(tile.getBlockPos(), tile.getBlockState(), saved, level.registryAccess()));
        TileInfusionMatrix loaded = matrix(helper, centre);
        helper.assertTrue(loaded != tile && loaded.crafting && loaded.stability == tile.stability, "state after loading");
        // instability 4 may throw an item off, so only ask for the result when nothing was lost
        run(helper, loaded, 5 * 16);
        if (loaded.stability >= 0.0F) {
            assertStack(helper, ((TilePedestal) level.getBlockEntity(centre)).getTheItem(), ModBlocks.CRYSTAL_VITIUM.get().asItem(), 1, "result after loading");
        }
        helper.succeed();
    }

    private static void pedestal(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(TABLE);
        helper.setBlock(TABLE, ModBlocks.PEDESTAL_ARCANE.get());
        TilePedestal tile = helper.getBlockEntity(TABLE, TilePedestal.class);
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(absolute.above()));
        ItemStack sticks = new ItemStack(Items.STICK, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, sticks);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        BlockState state = helper.getBlockState(TABLE);
        state.useItemOn(sticks, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        assertStack(helper, tile.getTheItem(), Items.STICK, 1, "on the pedestal");
        helper.assertValueEqual(sticks.getCount(), 2, "left in the hand");
        helper.assertFalse(tile.canPlaceItem(0, sticks), "a second item");
        // full: the click takes the item back, whatever is in the hand
        helper.assertTrue(state.useItemOn(sticks, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit) == InteractionResult.TRY_WITH_EMPTY_HAND, "falls through");
        state.useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(tile.isEmpty(), "taken back");
        helper.assertItemEntityCountIs(Items.STICK, TABLE, 3.0, 1);
        // hoppers and pipes: one item at most
        var handler = helper.getLevel().getCapability(Capabilities.Item.BLOCK, absolute, Direction.UP);
        try (var transaction = Transaction.openRoot()) {
            helper.assertValueEqual(handler.insert(ItemResource.of(Items.STICK), 5, transaction), 1, "inserted by a pipe");
            transaction.commit();
        }
        assertStack(helper, tile.getTheItem(), Items.STICK, 1, "from the pipe");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    private static ItemStack pearl(int damage) {
        ItemStack pearl = new ItemStack(ModItems.PRIMORDIAL_PEARL.get());
        pearl.setDamageValue(damage);
        return pearl;
    }

    private static void primordialPearl(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 500);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        ItemStack construct = new ItemStack(ModBlocks.METAL_ALCHEMICAL.get(), 2);
        ItemStack plate = new ItemStack(ModItems.PLATE_VOID.get(), 2);
        ItemStack[] grid = {ItemStack.EMPTY, construct, ItemStack.EMPTY, plate, pearl(6), plate.copy(), ItemStack.EMPTY, construct.copy(), ItemStack.EMPTY};
        for (int slot = 0; slot < grid.length; slot++) {
            tile.inventoryCraft.setItem(slot, grid[slot]);
        }
        setCrystals(tile, Aspect.EARTH, 2);
        setCrystals(tile, Aspect.FIRE, 2);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), ModBlocks.METAL_ALCHEMICAL_ADVANCED.asItem(), 1, "crafted");
        helper.assertValueEqual(tile.getAura(), 300, "aura after crafting");
        helper.assertValueEqual(tile.inventoryCraft.getItem(4).getDamageValue(), 7, "the pearl wore off");
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(tile.inventoryCraft.getItem(4).isEmpty(), "the last use takes the pearl");
        for (int damage = 0; damage < ItemPrimordialPearl.USES; damage++) {
            String name = damage < 3 ? "Primordial Pearl" : damage < 6 ? "Primordial Nodule" : "Primordial Mote";
            helper.assertValueEqual(pearl(damage).getHoverName().getString(), name, "name at " + damage);
        }
        AnvilMenu anvil = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(TABLE)));
        anvil.getSlot(0).set(pearl(5));
        anvil.getSlot(1).set(pearl(5));
        helper.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "an anvil repairs no pearl");
        helper.assertTrue(craft(helper, pearl(5), pearl(5)).isEmpty(), "nor does the grid");
        helper.succeed();
    }

    private static void rechargePedestal(GameTestHelper helper) {
        TileRechargePedestal tile = device(helper, TABLE, ModBlocks.RECHARGE_PEDESTAL.get(), Direction.UP, TileRechargePedestal.class);
        setVis(helper, 12);
        BlockPos absolute = helper.absolutePos(TABLE);
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(absolute.above()));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        BlockState state = helper.getBlockState(TABLE);
        state.useItemOn(new ItemStack(Items.STICK), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(tile.isEmpty(), "nothing that holds no vis");
        state.useItemOn(new ItemStack(ModItems.TRAVELLER_BOOTS.get()), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        assertStack(helper, tile.getTheItem(), ModItems.TRAVELLER_BOOTS.get(), 1, "on the pedestal");
        runDevices(helper, 10);
        helper.assertValueEqual(RechargeHelper.getCharge(tile.getTheItem()), 5, "twice a second");
        runDevices(helper, 40);
        helper.assertValueEqual(RechargeHelper.getCharge(tile.getTheItem()), 12, "all of the aura");
        helper.assertValueEqual(tile.getAspects().getAmount(Aspect.ENERGY), 12, "shown to goggles");
        RechargeHelper.rechargeItemBlindly(tile.getTheItem(), player, 1000);
        helper.assertValueEqual(RechargeHelper.getCharge(tile.getTheItem()), 240, "full");
        state.useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(tile.isEmpty(), "taken back");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    private static void travellerBoots(GameTestHelper helper) {
        ItemStack boots = new ItemStack(ModItems.TRAVELLER_BOOTS.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(TABLE.above(2))));
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.zza = 1.0F;
        player.tickCount = 20;
        ItemBootsTraveller.tick(player);
        helper.assertFalse(ItemBootsTraveller.isActive(player), "empty boots do nothing");
        assertClose(helper, player.maxUpStep(), 0.6, "step without vis");
        assertClose(helper, jump(player), 0.42, "jump without vis");
        assertClose(helper, airSpeed(player), 0.02 * 0.91, "in the air without vis");

        RechargeHelper.rechargeItemBlindly(boots, player, 2);
        ItemBootsTraveller.tick(player);
        helper.assertValueEqual(RechargeHelper.getCharge(boots), 1, "one vis");
        helper.assertValueEqual(boots.get(ModDataComponents.ENERGY), 60, "lasts a minute");
        assertClose(helper, player.maxUpStep(), 1.0, "step");
        assertClose(helper, jump(player), 0.42 + 0.275, "jump");
        assertClose(helper, airSpeed(player), 0.05 * 0.91, "in the air");
        player.setShiftKeyDown(true);
        ItemBootsTraveller.tick(player);
        assertClose(helper, player.maxUpStep(), 0.6, "sneaking");

        player.setHealth(20.0F);
        player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 3.0F);
        assertClose(helper, player.getHealth(), 20.0, "a short fall");
        player.invulnerableTime = 0;
        player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 10.0F);
        assertClose(helper, player.getHealth(), 16.0, "a long fall");
        helper.succeed();
    }

    private static double jump(Player player) {
        player.setDeltaMovement(Vec3.ZERO);
        player.jumpFromGround();
        return player.getDeltaMovement().y;
    }

    private static double airSpeed(Player player) {
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(false);
        player.travel(new Vec3(0.0, 0.0, 1.0));
        return player.getDeltaMovement().horizontalDistance();
    }

    private static List<BlockPos> glimmers(GameTestHelper helper, BlockPos lamp) {
        BlockPos at = helper.absolutePos(lamp);
        return BlockPos.betweenClosedStream(at.offset(-15, -15, -15), at.offset(15, 15, 15))
                .filter(pos -> helper.getLevel().getBlockState(pos).is(ModBlocks.EFFECT_GLIMMER.get())).map(BlockPos::immutable).toList();
    }

    /** All in one tick: the lights reach into the neighbouring tests. */
    private static void lampArcane(GameTestHelper helper) {
        BlockPos at = TABLE.above();
        helper.setBlock(TABLE, Blocks.STONE);
        TileLampArcane lamp = device(helper, at, ModBlocks.LAMP_ARCANE.get(), Direction.DOWN, TileLampArcane.class);
        helper.assertTrue(helper.getBlockState(at).getLightEmission() == 15, "lit");
        for (int i = 0; i < 2000; i++) {
            lamp.spreadLight(helper.getLevel());
        }
        List<BlockPos> lights = glimmers(helper, at);
        helper.assertFalse(lights.isEmpty(), "no lights"); // few: the walls around the test are in the way
        lights.forEach(pos -> helper.assertTrue(BlockUtils.hasLOS(helper.getLevel(), helper.absolutePos(at), pos), "in sight"));
        helper.setBlock(at.above(2), Blocks.STONE);
        helper.assertFalse(BlockUtils.hasLOS(helper.getLevel(), helper.absolutePos(at), helper.absolutePos(at.above(4))), "behind a stone");
        helper.setBlock(at.east(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(helper.getBlockState(at).getLightEmission() == 0 && glimmers(helper, at).isEmpty(), "redstone puts out all lights");
        helper.setBlock(at.east(), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(at).getLightEmission() == 15, "lit again");
        for (int i = 0; i < 2000; i++) {
            lamp.spreadLight(helper.getLevel());
        }
        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, at);
        helper.assertTrue(glimmers(helper, at).isEmpty(), "no lights without the lamp");
        helper.assertItemEntityCountIs(ModBlocks.LAMP_ARCANE.asItem(), at, 2.0, 1);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    private static void lampGrowth(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.PLANT, 10);
        TileLampGrowth lamp = device(helper, TABLE.above(), ModBlocks.LAMP_GROWTH.get(), Direction.DOWN, TileLampGrowth.class);
        lamp.tick(helper.getLevel());
        helper.assertTrue(helper.getBlockState(TABLE.above()).getLightEmission() == 0, "off without essentia");
        for (int i = 0; i < 8; i++) {
            lamp.tick(helper.getLevel());
        }
        helper.assertTrue(helper.getBlockState(TABLE.above()).getLightEmission() == 15, "lit");
        helper.assertValueEqual(jar.amount, 8, "one to burn and one in store");

        helper.assertFalse(feedsPlants(helper, lamp), "nothing to feed");
        BlockPos field = TABLE.offset(2, 0, 2);
        helper.setBlock(field.below(), Blocks.FARMLAND);
        helper.setBlock(field, Blocks.WHEAT);
        helper.assertTrue(feedsPlants(helper, lamp), "young wheat");
        helper.setBlock(field, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        helper.assertFalse(feedsPlants(helper, lamp), "ripe wheat");
        helper.setBlock(field, Blocks.GRASS_BLOCK);
        helper.assertFalse(feedsPlants(helper, lamp), "grass block");
        helper.setBlock(field, Blocks.AIR);
        helper.setBlock(TABLE.above(), Blocks.AIR);
        helper.setBlock(TABLE, Blocks.AIR); // or the transfusers of other tests would find the jar
        helper.succeed();
    }

    /** Whether a plant around the lamp gets a tick; two rounds, as the first one may be half over. */
    private static boolean feedsPlants(GameTestHelper helper, TileLampGrowth lamp) {
        lamp.charges = 1000;
        for (int i = 0; i < 2 * 13 * 13; i++) {
            lamp.tick(helper.getLevel());
        }
        return lamp.charges < 1000;
    }

    private static void lampFertility(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.DESIRE, 20);
        device(helper, TABLE.above(), ModBlocks.LAMP_FERTILITY.get(), Direction.DOWN, TileLampFertility.class);
        Animal first = helper.spawn(EntityType.GOAT, TABLE.offset(2, 1, 2));
        runDevices(helper, 20);
        helper.assertFalse(first.isInLove(), "alone");
        Animal second = helper.spawn(EntityType.GOAT, TABLE.offset(3, 1, 2));
        runDevices(helper, 300);
        helper.assertTrue(first.isInLove() && second.isInLove(), "a pair in love");
        helper.assertValueEqual(jar.amount, 5, "ten charges, and the five that the pair took");
        helper.killAllEntitiesOfClass(Goat.class);
        helper.setBlock(TABLE.above(), Blocks.AIR);
        helper.setBlock(TABLE, Blocks.AIR); // or the transfusers of other tests would find the jar
        helper.succeed();
    }

    private static void levitator(GameTestHelper helper) {
        TileLevitator tile = device(helper, TABLE, ModBlocks.LEVITATOR.get(), Direction.UP, TileLevitator.class);
        setVis(helper, 50);
        ItemEntity item = helper.spawnItem(Items.STICK, new Vec3(0.5, 3.5, 0.5));
        item.setDeltaMovement(Vec3.ZERO);
        tick(helper.getLevel(), tile);
        helper.assertTrue(item.getDeltaMovement().y == 0.0, "looks one block further every tick");
        for (int i = 0; i < 8; i++) {
            tick(helper.getLevel(), tile);
        }
        assertClose(helper, item.getDeltaMovement().y, 0.35, "lifted");
        assertClose(helper, AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE)), 49.0, "one vis");
        helper.setBlock(TABLE.east(), Blocks.REDSTONE_BLOCK);
        item.setDeltaMovement(Vec3.ZERO);
        tick(helper.getLevel(), tile);
        helper.assertTrue(item.getDeltaMovement().y == 0.0, "off");
        helper.setBlock(TABLE.east(), Blocks.AIR);
        helper.setBlock(TABLE.above(2), Blocks.STONE);
        for (int i = 0; i < 8; i++) {
            tick(helper.getLevel(), tile);
        }
        item.setDeltaMovement(Vec3.ZERO);
        tick(helper.getLevel(), tile);
        helper.assertTrue(item.getDeltaMovement().y == 0.0, "behind a stone");

        BlockPos absolute = helper.absolutePos(TABLE);
        ServerPlayer player = player(helper);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        player.setPos(Vec3.atBottomCenterOf(absolute.above()));
        player.setXRot(90.0F);
        helper.assertValueEqual(tile.getCost(), 16, "8 blocks");
        helper.getBlockState(TABLE).useWithoutItem(helper.getLevel(), player, hit);
        helper.assertValueEqual(tile.getCost(), 32, "16 blocks");
        player.setPos(player.position().add(0.4, 0.0, 0.0));
        helper.getBlockState(TABLE).useWithoutItem(helper.getLevel(), player, hit);
        helper.assertValueEqual(tile.getCost(), 32, "past the button");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    /** Explosions throw them out of the bounds of the test. */
    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(16.0)).forEach(ItemEntity::discard);
    }

    private static List<EntityFluxRift> rifts(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(EntityFluxRift.class, new AABB(helper.absolutePos(TABLE)).inflate(40.0));
    }

    private static EntityFluxRift rift(GameTestHelper helper, BlockPos pos, int size) {
        EntityFluxRift rift = new EntityFluxRift(ModEntities.FLUX_RIFT.get(), helper.getLevel());
        rift.setRiftSeed(1234);
        rift.setRiftSize(size);
        rift.setPos(helper.absolutePos(pos).getCenter());
        helper.getLevel().addFreshEntity(rift);
        return rift;
    }

    private static void setFlux(GameTestHelper helper, float flux) {
        BlockPos pos = helper.absolutePos(TABLE);
        AuraHelper.drainFlux(helper.getLevel(), pos, Float.MAX_VALUE, false);
        AuraHandler.addFlux(helper.getLevel(), pos, flux);
    }

    private static void riftOpens(GameTestHelper helper) {
        BlockPos corner = helper.getLevel().getChunkAt(helper.absolutePos(TABLE)).getPos().getWorldPosition();
        setFlux(helper, 8.0F);
        EntityFluxRift.createRift(helper.getLevel(), corner);
        helper.assertTrue(rifts(helper).isEmpty(), "too little flux");
        setFlux(helper, 100.0F);
        EntityFluxRift.createRift(helper.getLevel(), corner);
        EntityFluxRift.createRift(helper.getLevel(), corner);
        helper.assertValueEqual(rifts(helper).size(), 1, "rifts, never two together");
        helper.assertValueEqual(rifts(helper).getFirst().getRiftSize(), 17, "size");
        assertClose(helper, AuraHandler.getFlux(helper.getLevel(), helper.absolutePos(TABLE)), 100.0 - Math.sqrt(300.0), "flux left");
        rifts(helper).forEach(EntityFluxRift::discard);
        setFlux(helper, 0.0F);
        helper.succeed();
    }

    private static void riftLives(GameTestHelper helper) {
        EntityFluxRift rift = rift(helper, TABLE.above(3), 30);
        helper.assertValueEqual(rift.points.size(), 22, "points");
        helper.assertTrue(rift.getBoundingBox().getSize() > 1.0, "the box follows the shape");
        ServerPlayer scanner = novice(helper);
        ScanningManager.scanTheThing(scanner, rift);
        helper.assertTrue(ThaumcraftCapabilities.getKnowledge(scanner).isResearchKnown("!FluxRift")
                && ThaumcraftCapabilities.getKnowledge(scanner).isResearchKnown("f_toomuchflux"), "scanned");
        AABB box = rift.getBoundingBox();
        rift.setPos(rift.position().add(1.0, 0.0, 0.0));
        assertClose(helper, rift.getBoundingBox().minX, box.minX + 1.0, "the box moves along");
        rift.setPos(rift.position().add(-1.0, 0.0, 0.0));

        BlockPos.betweenClosed(TABLE.offset(-1, 2, -1), TABLE.offset(1, 4, 1)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(TABLE.above(3), Blocks.BEDROCK);
        Animal goat = helper.spawn(EntityType.GOAT, TABLE.above(3));
        setFlux(helper, 100.0F);
        float least = 0.0F; // the events make it more stable again
        for (int i = 0; i < 700; i++) {
            goat.setPos(rift.position());
            goat.invulnerableTime = 0;
            rift.tickCount++;
            rift.tick();
            least = Math.min(least, rift.getRiftStability());
        }
        helper.assertTrue(BlockPos.betweenClosedStream(TABLE.offset(-1, 2, -1), TABLE.offset(1, 4, 1))
                .anyMatch(pos -> helper.getBlockState(pos).isAir()), "stone torn out");
        helper.assertBlockPresent(Blocks.BEDROCK, TABLE.above(3));
        helper.assertTrue(goat.isDeadOrDying(), "hurts");
        helper.assertTrue(rift.getRiftSize() > 30, "grows on flux");
        helper.assertTrue(least < 0.0F && !rift.getCollapse(), "less stable");
        rift.discard();
        setFlux(helper, 0.0F);
        clearItems(helper);
        goat.discard(); // no company for the lamp of fertility
        helper.succeed();
    }

    private static void riftCollapses(GameTestHelper helper) {
        EntityFluxRift rift = rift(helper, TABLE.above(3), 25);
        rift.setRiftStability(-30.0F);
        EntityCausalityCollapser thrown = new EntityCausalityCollapser(ModEntities.CAUSALITY_COLLAPSER.get(), helper.getLevel());
        thrown.setPos(rift.position().add(0.0, 0.6, 0.0));
        thrown.setDeltaMovement(0.0, -0.1, 0.0);
        Animal pig = helper.spawn(EntityType.PIG, TABLE.above(2));
        pig.setInvulnerable(true);
        pig.setNoAi(true);
        helper.getLevel().addFreshEntity(thrown);
        for (int i = 0; i < 40 && !thrown.isRemoved(); i++) {
            thrown.tick();
        }
        helper.assertTrue(rift.getCollapse(), "the collapser started it");
        for (int i = 0; i < 30 && !rift.isRemoved(); i++) {
            pig.setPos(rift.position().add(0.0, -1.0, 0.0));
            rift.tick();
        }
        helper.assertTrue(rift.isRemoved(), "gone");
        int seeds = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(rift.position(), rift.position()).inflate(5.0)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.VOID_SEED)).mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(seeds, 5, "void seeds, the root of the size");
        helper.assertTrue(pig.hasEffect(ModMobEffects.FLUX_TAINT) && pig.hasEffect(MobEffects.WEAKNESS), "a very unstable one leaves its mark");
        clearItems(helper);
        setFlux(helper, 0.0F);
        pig.discard(); // no company for the lamp of fertility
        helper.succeed();
    }

    private static void voidSiphon(GameTestHelper helper) {
        TileVoidSiphon siphon = device(helper, TABLE, ModBlocks.VOID_SIPHON.get(), Direction.UP, TileVoidSiphon.class);
        EntityFluxRift rift = rift(helper, TABLE.above(4), 100);
        runDevices(helper, 20);
        helper.assertValueEqual(siphon.progress, 10, "the root of the size");
        assertClose(helper, rift.getRiftStability(), -10.0 / 15.0, "stability");
        helper.setBlock(TABLE.above(3), Blocks.STONE);
        runDevices(helper, 20);
        helper.assertValueEqual(siphon.progress, 10, "a stone between");
        helper.setBlock(TABLE.above(3), Blocks.AIR);
        helper.setBlock(TABLE.east(), Blocks.REDSTONE_BLOCK);
        runDevices(helper, 20);
        helper.assertValueEqual(siphon.progress, 10, "redstone");
        helper.setBlock(TABLE.east(), Blocks.AIR);
        siphon.progress = 1995;
        runDevices(helper, 20);
        assertStack(helper, siphon.getTheItem(), ModItems.VOID_SEED.get(), 1, "made");
        siphon.progress = 1995;
        runDevices(helper, 20);
        assertStack(helper, siphon.getTheItem(), ModItems.VOID_SEED.get(), 2, "stacks up");
        ContainerVoidSiphon menu = new ContainerVoidSiphon(0, player(helper).getInventory(), siphon);
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(ModItems.VOID_SEED.get())) || siphon.canPlaceItem(0, new ItemStack(ModItems.VOID_SEED.get())), "nothing goes in");
        menu.quickMoveStack(player(helper), 0);
        helper.assertTrue(siphon.getTheItem().isEmpty(), "taken");
        rift.discard();
        helper.succeed();
    }

    private static void loot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int rarity = 0; rarity < 3; rarity++) {
            Set<Item> seen = new HashSet<>();
            for (int i = 0; i < 5000; i++) {
                ItemStack stack = LootBags.generate(rarity, level.getRandom(), level.registryAccess());
                helper.assertFalse(stack.isEmpty(), "empty loot");
                seen.add(stack.getItem());
            }
            helper.assertTrue(seen.contains(Items.GOLD_NUGGET) && seen.contains(Items.POTION), "usual loot");
            helper.assertValueEqual(seen.stream().anyMatch(item -> new ItemStack(item).has(DataComponents.EQUIPPABLE)), rarity > 0, "armour in " + rarity);
        }
        helper.setBlock(TABLE, ModBlocks.LOOT_URN_RARE.get());
        BlockPos pos = helper.absolutePos(TABLE);
        int drops = Block.getDrops(helper.getBlockState(TABLE), level, pos, null).size();
        helper.assertTrue(drops >= 3 && drops <= 5, "drops of a rare urn: " + drops);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> whole = Block.getDrops(helper.getBlockState(TABLE), level, pos, null, null, silk);
        helper.assertTrue(whole.size() == 1 && whole.getFirst().is(ModBlocks.LOOT_URN_RARE.asItem()), "silk touch");

        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(pos.above()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LOOT_BAG_COMMON.get(), 2));
        clearItems(helper);
        ModItems.LOOT_BAG_COMMON.get().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "one bag opened");
        int items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0)).size();
        helper.assertTrue(items >= 8 && items <= 12, "things in the bag: " + items);
        clearItems(helper);
        helper.succeed();
    }

    private static void fluxSponge(GameTestHelper helper) {
        setFlux(helper, 50.0F);
        rift(helper, TABLE.above(3), 10);
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(TABLE)));
        ModItems.CREATIVE_FLUX_SPONGE.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        assertClose(helper, AuraHandler.getFlux(helper.getLevel(), helper.absolutePos(TABLE)), 0.0, "flux");
        helper.assertValueEqual(rifts(helper).size(), 1, "the rift stays");
        player.setShiftKeyDown(true);
        ModItems.CREATIVE_FLUX_SPONGE.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(rifts(helper).isEmpty(), "sneaking removes rifts");
        helper.succeed();
    }

    /** With the connections that a player would get. */
    private static void place(GameTestHelper helper, BlockPos pos, Block block) {
        BlockPos absolute = helper.absolutePos(pos);
        helper.getLevel().setBlockAndUpdate(absolute, Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), absolute));
    }

    private static void inlay(GameTestHelper helper) {
        BlockPos row = TABLE.above();
        BlockPos pedestal = helper.absolutePos(row.east(4));
        for (int x = 0; x <= 4; x++) {
            helper.setBlock(TABLE.east(x), Blocks.STONE);
        }
        TileStabilizer stabilizer = device(helper, row, ModBlocks.STABILIZER.get(), Direction.UP, TileStabilizer.class);
        for (int x = 1; x <= 3; x++) {
            place(helper, row.east(x), ModBlocks.INLAY.get());
        }
        place(helper, row.east(4), ModBlocks.PEDESTAL_ARCANE.get());
        BlockState first = helper.getBlockState(row.east());
        helper.assertTrue(first.getValue(BlockInlay.SIDES.get(Direction.WEST)) == BlockInlay.Attachment.EXT
                && first.getValue(BlockInlay.SIDES.get(Direction.EAST)) == BlockInlay.Attachment.SIDE
                && first.getValue(BlockInlay.SIDES.get(Direction.NORTH)) == BlockInlay.Attachment.NONE, "connections: " + first);
        helper.assertValueEqual(charges(helper, row), List.of(0, 0, 0, 0), "charge without energy");

        runDevices(helper, 320);
        helper.assertValueEqual(stabilizer.getEnergy(), 15, "energy, one a second");
        helper.assertValueEqual(charges(helper, row), List.of(15, 14, 13, 12), "charge");
        helper.assertValueEqual(BlockInlay.findStabilizer(helper.getLevel(), pedestal), helper.absolutePos(row), "found from the pedestal");
        helper.setBlock(row.east(2), Blocks.AIR);
        helper.assertValueEqual(charges(helper, row), List.of(15, 0, 0, 0), "charge after a cut");
        helper.assertTrue(BlockInlay.findStabilizer(helper.getLevel(), pedestal) == null, "cut off");
        place(helper, row.east(2), ModBlocks.INLAY.get());
        helper.assertValueEqual(charges(helper, row), List.of(15, 14, 13, 12), "charge after the repair");
        helper.assertTrue(stabilizer.mitigate(12) && !stabilizer.mitigate(12), "all or nothing");
        helper.assertValueEqual(charges(helper, row), List.of(3, 2, 1, 0), "charge follows the energy");

        helper.setBlock(TABLE.east(2), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(row.east(2)).isAir(), "needs a floor");
        helper.assertItemEntityCountIs(ModBlocks.INLAY.asItem(), row, 6.0, 1);
        clearItems(helper);
        setFlux(helper, 0.0F);
        helper.succeed();
    }

    private static List<Integer> charges(GameTestHelper helper, BlockPos row) {
        return IntStream.rangeClosed(1, 4).mapToObj(x -> helper.getBlockState(row.east(x)).getValueOrElse(BlockInlay.CHARGE, 0)).toList();
    }

    private static void stabilizer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityFluxRift rift = rift(helper, TABLE.above(4), 10);
        rift.setRiftStability(-10.0F);
        TileStabilizer calming = device(helper, TABLE, ModBlocks.STABILIZER.get(), Direction.UP, TileStabilizer.class);
        runDevices(helper, 20);
        helper.assertValueEqual(calming.getEnergy(), 0, "energy spent on the rift");
        assertClose(helper, rift.getRiftStability(), -9.875, "stability of the rift");
        rift.discard();
        helper.setBlock(TABLE, Blocks.AIR);

        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        TilePedestal pedestal = pedestalAt(helper, centre.offset(4, 0, 0), new ItemStack(Items.STICK));
        BlockPos pos = centre.offset(5, 0, 0);
        level.setBlockAndUpdate(pos, ModBlocks.STABILIZER.get().defaultBlockState());
        TileStabilizer stabilizer = (TileStabilizer) level.getBlockEntity(pos);
        for (int i = 0; i < 320; i++) {
            TileStabilizer.tick(level, pos, stabilizer.getBlockState(), stabilizer);
        }
        run(helper, look(helper, centre), 1);
        matrix(helper, centre).instabilityEvent(level, 0);
        helper.assertFalse(pedestal.isEmpty(), "the stabilizer holds the item");
        helper.assertTrue(stabilizer.getEnergy() >= 5 && stabilizer.getEnergy() <= 10, "for 5 to 10 energy, left " + stabilizer.getEnergy());
        stabilizer.mitigate(stabilizer.getEnergy());
        matrix(helper, centre).instabilityEvent(level, 0);
        helper.assertTrue(pedestal.isEmpty(), "nothing left to hold it");
        level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0)).forEach(Entity::discard);
        setFlux(helper, 0.0F);
        helper.succeed();
    }

    private static void visBattery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        int base = AuraHelper.getAuraBase(level, pos);
        helper.assertTrue(base > 20, "aura base " + base);
        helper.setBlock(TABLE, ModBlocks.VIS_BATTERY.get());
        for (int i = 0; i < 12; i++) {
            setVis(helper, base);
            level.getBlockState(pos).tick(level, pos, level.getRandom());
            assertClose(helper, AuraHelper.getVis(level, pos), i < 10 ? base - 1 : base, "vis after charging " + i);
        }
        BlockState full = level.getBlockState(pos);
        helper.assertTrue(full.getValue(BlockVisBattery.CHARGE) == 10 && full.getLightEmission() == 10
                && full.getAnalogOutputSignal(level, pos, Direction.UP) == 10, "full: " + full);
        setVis(helper, base * 0.8F);
        full.tick(level, pos, level.getRandom());
        helper.assertValueEqual(level.getBlockState(pos).getValue(BlockVisBattery.CHARGE), 10, "keeps it in between");
        setVis(helper, base * 0.5F);
        full.tick(level, pos, level.getRandom());
        helper.assertValueEqual(level.getBlockState(pos).getValue(BlockVisBattery.CHARGE), 9, "gives back");
        assertClose(helper, AuraHelper.getVis(level, pos), base * 0.5F + 1.0F, "vis given back");
        setVis(helper, base);
        helper.setBlock(TABLE.east(), Blocks.REDSTONE_BLOCK);
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        helper.assertValueEqual(level.getBlockState(pos).getValue(BlockVisBattery.CHARGE), 8, "emptied by redstone");
        helper.succeed();
    }

    private static void visGenerator(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        MACHINE.set(0);
        helper.setBlock(TABLE.east(), Blocks.LODESTONE);
        BlockState placed = ModBlocks.VIS_GENERATOR.get().getStateForPlacement(new BlockPlaceContext(player(helper), InteractionHand.MAIN_HAND,
                new ItemStack(ModBlocks.VIS_GENERATOR.get()), new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        helper.assertValueEqual(placed.getValue(BlockVisGenerator.FACING), Direction.EAST, "turns to the machine");
        helper.assertValueEqual(MACHINE.getAmountAsInt(), 0, "only asked");
        TileVisGenerator tile = device(helper, TABLE, ModBlocks.VIS_GENERATOR.get(), Direction.EAST, TileVisGenerator.class);
        setVis(helper, 5.0F);
        runDevices(helper, 1);
        helper.assertValueEqual(tile.energy.getAmountAsInt(), 980, "energy left of one vis");
        assertClose(helper, AuraHelper.getVis(level, pos), 4.0, "vis");
        runDevices(helper, 49);
        helper.assertValueEqual(MACHINE.getAmountAsInt(), 1000, "energy in the machine");
        assertClose(helper, AuraHelper.getVis(level, pos), 4.0, "vis lasts for 50 ticks");
        helper.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, pos, Direction.EAST) != null
                && level.getCapability(Capabilities.Energy.BLOCK, pos, Direction.UP) == null, "energy on the front only");
        helper.setBlock(TABLE.above(), Blocks.REDSTONE_BLOCK);
        runDevices(helper, 10);
        helper.assertValueEqual(MACHINE.getAmountAsInt(), 1000, "stopped by redstone");
        helper.succeed();
    }

    private static void condenser(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = TABLE.above(2); // the same chunk as the flux of setFlux
        place(helper, pos.above(), ModBlocks.CONDENSER_LATTICE.get());
        helper.assertTrue(helper.getBlockState(pos.above()).isAir(), "no lattice without a condenser");
        TileAlembic alembic = device(helper, pos.west(), ModBlocks.ALEMBIC.get(), Direction.EAST, TileAlembic.class);
        alembic.addToContainer(Aspect.FIRE, 30);
        TileCondenser tile = device(helper, pos, ModBlocks.CONDENSER.get(), Direction.UP, TileCondenser.class);
        for (int i = 1; i <= 9; i++) {
            place(helper, pos.above(i), ModBlocks.CONDENSER_LATTICE.get());
        }
        helper.assertTrue(helper.getBlockState(pos.above(8)).is(ModBlocks.CONDENSER_LATTICE) && helper.getBlockState(pos.above(9)).isAir(), "8 blocks high");
        helper.setBlock(pos.above(4), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(pos.above(8)).isAir(), "the rest falls off");

        // 0.85 for the condenser and the first piece, 0.7 for the second, nothing for the last
        setFlux(helper, 50.0F);
        runDevices(helper, 564);
        helper.assertTrue(tile.interval == 564 && tile.cost == 5, "3 pieces: " + tile.interval + " ticks, " + tile.cost + " essentia");
        helper.assertValueEqual(alembic.amount, 0, "essentia left in the alembic");
        assertClose(helper, AuraHelper.getFlux(level, helper.absolutePos(pos)), 49.0, "flux in the aura");
        helper.assertTrue(tile.takeEssentia(Aspect.FLUX, 1, Direction.UP) == 0 && tile.takeEssentia(Aspect.FLUX, 5, Direction.DOWN) == 1, "one flux, from below");

        for (int i = 1; i <= 3; i++) { // one in 50 clogs a piece
            place(helper, pos.above(i), i == 1 ? ModBlocks.CONDENSER_LATTICE_DIRTY.get() : ModBlocks.CONDENSER_LATTICE.get());
        }
        runDevices(helper, 1);
        helper.assertValueEqual(tile.interval, 0, "stopped by the clogged first piece");
        ServerPlayer player = player(helper);
        ItemStack filters = new ItemStack(ModItems.FILTER.get(), 2);
        BlockPos dirty = helper.absolutePos(pos.above());
        player.setItemInHand(InteractionHand.MAIN_HAND, filters);
        level.getBlockState(dirty).useItemOn(filters, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(dirty), Direction.EAST, dirty, false));
        BlockState cleaned = level.getBlockState(dirty);
        helper.assertTrue(cleaned.is(ModBlocks.CONDENSER_LATTICE) && cleaned.getValue(BlockStateProperties.DOWN) && cleaned.getValue(BlockStateProperties.UP)
                && filters.getCount() == 1, "cleaned with a filter: " + cleaned);
        runDevices(helper, 1);
        helper.assertValueEqual(tile.interval, 564, "works again");
        clearItems(helper);
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(helper.getBlockState(pos.above()).isAir() && helper.getBlockState(pos.above(3)).isAir(), "falls off without the condenser");
        helper.assertItemEntityCountIs(ModBlocks.CONDENSER_LATTICE.asItem(), pos, 8.0, 3);
        clearItems(helper);
        setFlux(helper, 0.0F);
        helper.setBlock(pos.west(), Blocks.AIR);
        helper.succeed();
    }

    /** Four furnaces, each with its bars at another side. */
    private static void infernalFurnaceBuild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        DustTriggerMultiblock trigger = ModDustTriggers.BLUEPRINTS.get(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "infernalfurnace"));
        BlockPos base = helper.absolutePos(TABLE.above(6));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos centre = base.relative(side, 4);
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
                boolean corner = p.getX() != centre.getX() && p.getZ() != centre.getZ();
                level.setBlockAndUpdate(p, (corner ? Blocks.NETHER_BRICKS : Blocks.OBSIDIAN).defaultBlockState());
            }
            level.setBlockAndUpdate(centre.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(centre, Blocks.LAVA.defaultBlockState());
            helper.assertTrue(trigger.getValidFace(level, player, centre, Direction.UP) == null, "no bars");
            level.setBlockAndUpdate(centre.relative(side), Blocks.IRON_BARS.defaultBlockState());
            IDustTrigger.Placement placement = trigger.getValidFace(level, player, centre, Direction.UP);
            helper.assertTrue(placement != null, "found facing " + side);
            trigger.execute(level, player, centre, placement, Direction.UP);
        }
        helper.startSequence().thenWaitUntil(() -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos centre = base.relative(side, 4);
                BlockState furnace = level.getBlockState(centre);
                helper.assertTrue(furnace.is(ModBlocks.INFERNAL_FURNACE.get()), "a furnace at " + side);
                helper.assertValueEqual(furnace.getValue(BlockInfernalFurnace.FACING), side.getOpposite(), "facing");
                helper.assertTrue(level.isEmptyBlock(centre.relative(side)), "the bars are gone: " + side + " " + level.getBlockState(centre.relative(side)));
                helper.assertTrue(level.getBlockState(centre.offset(1, 1, 1)).is(ModBlocks.PLACEHOLDER_BRICK.get())
                        && level.getBlockState(centre.below()).is(ModBlocks.PLACEHOLDER_OBSIDIAN.get()), "the shell");
            }
        }).thenExecute(() -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos centre = base.relative(side, 4);
                BlockPos broken = side == Direction.NORTH ? centre : centre.offset(1, 1, 1); // the pool or a part of the shell
                level.removeBlock(broken, false);
                helper.assertTrue(level.getBlockState(centre).is(Blocks.LAVA), "lava again");
                helper.assertTrue(level.getBlockState(centre.relative(side)).is(Blocks.IRON_BARS), "bars again");
                helper.assertTrue(level.getBlockState(centre.offset(-1, -1, -1)).is(Blocks.NETHER_BRICKS)
                        && level.getBlockState(centre.below()).is(Blocks.OBSIDIAN), "the shell again");
                for (BlockPos p : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }).thenSucceed();
    }

    private static void infernalFurnace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        TileInfernalFurnace tile = device(helper, TABLE, ModBlocks.INFERNAL_FURNACE.get(), Direction.UP, TileInfernalFurnace.class);
        BlockState state = level.getBlockState(pos);
        setVis(helper, 0);
        helper.assertTrue(level.getCapability(Capabilities.Item.BLOCK, pos, Direction.NORTH) == null, "filled from above only");
        ResourceHandler<ItemResource> top = level.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(top.insert(ItemResource.of(Items.GOLD_ORE), 1, transaction), 1, "put in");
            helper.assertValueEqual(top.extract(ItemResource.of(Items.GOLD_ORE), 1, transaction), 0, "taken out");
        }
        for (Item thrown : List.of(Items.GOLD_ORE, Items.DIRT)) {
            ItemEntity item = helper.spawnItem(thrown, Vec3.atCenterOf(TABLE));
            item.setItem(new ItemStack(thrown, 60));
            item.setOnGround(true);
            item.tickCount = 10;
            state.entityInside(level, pos, item, InsideBlockEffectApplier.NOOP, true);
            helper.assertTrue(item.getItem().isEmpty(), "swallows " + thrown);
            item.discard();
        }
        helper.assertValueEqual(tile.items.getAmountAsInt(0), 60, "the dirt is destroyed");
        helper.assertTrue(tile.items.getResource(1).isEmpty(), "nothing but the ore");

        runDevices(helper, 140);
        helper.assertValueEqual(countItems(helper, TABLE.south(), Items.GOLD_INGOT), 0, "still smelting");
        runDevices(helper, 1);
        helper.assertValueEqual(countItems(helper, TABLE.south(), Items.GOLD_INGOT), 1, "in front of it");
        helper.assertValueEqual(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos).inflate(2.0)).size(), 1, "experience");
        setVis(helper, 20);
        runDevices(helper, 81);
        helper.assertValueEqual(countItems(helper, TABLE.south(), Items.GOLD_INGOT), 2, "faster with vis");
        assertClose(helper, AuraHelper.getVis(level, pos), 0.0, "vis for 20 items");
        device(helper, TABLE.north(2), ModBlocks.BELLOWS.get(), Direction.SOUTH, TileBellows.class);
        runDevices(helper, 61);
        helper.assertValueEqual(countItems(helper, TABLE.south(), Items.GOLD_INGOT), 3, "faster with bellows");
        runDevices(helper, 61 * 17);
        helper.assertValueEqual(tile.items.getAmountAsInt(0), 40, "20 items");
        runDevices(helper, 121 * 20);
        helper.assertValueEqual(tile.items.getAmountAsInt(0), 20, "slow again without vis");
        // 0.33 for each of 2 tries an item
        helper.assertTrue(countItems(helper, TABLE.south(), Items.GOLD_NUGGET) > 0, "a bonus");

        Cow cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(Vec3.atCenterOf(pos));
        cow.tickCount = 10;
        state.entityInside(level, pos, cow, InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(cow.getHealth() < cow.getMaxHealth() && cow.isOnFire(), "burns creatures");
        clearItems(helper);
        level.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos).inflate(4.0)).forEach(Entity::discard);
        setFlux(helper, 0.0F);
        for (Item item : List.of(Items.CHICKEN, Items.COD, Items.RAW_IRON, Items.DIAMOND_ORE, ModItems.CLUSTER_GOLD.get())) {
            helper.assertTrue(item.builtInRegistryHolder().getData(ModDataMaps.SMELTING_BONUS) != null, "bonus of " + item);
        }
        helper.succeed();
    }

    private static void hungryChest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        TileHungryChest chest = device(helper, TABLE, ModBlocks.HUNGRY_CHEST.get(), Direction.UP, TileHungryChest.class);
        BlockState state = level.getBlockState(pos);
        helper.assertValueEqual(state.getAnalogOutputSignal(level, pos, Direction.UP), 0, "empty");
        ItemEntity item = helper.spawnItem(Items.STICK, Vec3.atCenterOf(TABLE));
        item.setItem(new ItemStack(Items.STICK, 60));
        state.entityInside(level, pos, item, InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(item.isRemoved(), "eaten");
        assertStack(helper, chest.getItem(0), Items.STICK, 60, "in the chest");
        for (int slot = 1; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        ItemEntity rest = helper.spawnItem(Items.STICK, Vec3.atCenterOf(TABLE));
        rest.setItem(new ItemStack(Items.STICK, 10));
        state.entityInside(level, pos, rest, InsideBlockEffectApplier.NOOP, true);
        assertStack(helper, rest.getItem(), Items.STICK, 6, "no room for the rest");
        helper.assertValueEqual(state.getAnalogOutputSignal(level, pos, Direction.UP), 15, "full");
        rest.discard();
        chest.clearContent();
        helper.succeed();
    }

    /** Clicks what is under a player who looks straight down at x and z of the block. */
    private static InteractionResult clickFromAbove(GameTestHelper helper, BlockPos pos, double x, double z) {
        BlockPos absolute = helper.absolutePos(pos);
        ServerPlayer player = player(helper);
        player.setPos(absolute.getX() + x, absolute.getY() + 1.0, absolute.getZ() + z);
        player.setXRot(90.0F);
        return helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    /** One relay feeds another, so the signal between them can be weaker than 15. */
    private static void redstoneRelay(GameTestHelper helper) {
        BlockPos first = TABLE.north();
        for (BlockPos p : List.of(TABLE, first)) {
            helper.setBlock(p.below(), Blocks.STONE);
            helper.setBlock(p, ModBlocks.REDSTONE_RELAY.get());
        }
        helper.setBlock(first.north(), Blocks.REDSTONE_BLOCK);
        TileRedstoneRelay from = helper.getBlockEntity(first, TileRedstoneRelay.class);
        TileRedstoneRelay to = helper.getBlockEntity(TABLE, TileRedstoneRelay.class);
        Runnable on = () -> helper.assertBlockProperty(TABLE, BlockStateProperties.POWERED, true);
        Runnable off = () -> helper.assertBlockProperty(TABLE, BlockStateProperties.POWERED, false);
        helper.startSequence().thenWaitUntil(on).thenExecute(() -> {
            helper.assertValueEqual(signalSouth(helper), 15, "full signal");
            helper.assertTrue(clickFromAbove(helper, TABLE, 0.2, 0.5) == InteractionResult.PASS, "beside the knobs");
            clickFromAbove(helper, first, 0.75, 0.75);
            clickFromAbove(helper, TABLE, 0.5, 0.25);
            helper.assertTrue(from.getOut() == 1 && from.getIn() == 1 && to.getIn() == 2 && to.getOut() == 15,
                    "knobs: " + from.getIn() + " " + from.getOut() + " " + to.getIn() + " " + to.getOut());
        }).thenWaitUntil(off).thenExecute(() -> {
            helper.assertValueEqual(signalSouth(helper), 0, "too weak");
            clickFromAbove(helper, first, 0.75, 0.75);
            for (int i = 0; i < 7; i++) {
                clickFromAbove(helper, TABLE, 0.75, 0.75);
            }
        }).thenWaitUntil(on).thenExecute(() -> {
            helper.assertValueEqual(signalSouth(helper), 7, "the chosen signal");
            helper.setBlock(TABLE.below(), Blocks.AIR);
            helper.assertBlockNotPresent(ModBlocks.REDSTONE_RELAY.get(), TABLE);
            clearItems(helper);
        }).thenSucceed();
    }

    private static int signalSouth(GameTestHelper helper) {
        return helper.getLevel().getSignal(helper.absolutePos(TABLE), Direction.NORTH);
    }

    private static void arcaneEar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(TABLE, Blocks.STONE);
        helper.setBlock(TABLE.south(3), Blocks.STONE);
        TileArcaneEar ear = device(helper, TABLE.above(), ModBlocks.ARCANE_EAR.get(), Direction.UP, TileArcaneEar.class);
        TileArcaneEar toggle = device(helper, TABLE.south(3).above(), ModBlocks.ARCANE_EAR_TOGGLE.get(), Direction.UP, TileArcaneEar.class);
        BlockPos source = helper.absolutePos(TABLE.offset(3, 1, 0));
        BiConsumer<NoteBlockInstrument, Integer> play = (instrument, note) -> {
            level.setBlockAndUpdate(source, Blocks.NOTE_BLOCK.defaultBlockState()
                    .setValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT, instrument).setValue(BlockStateProperties.NOTE, note));
            level.getBlockState(source).triggerEvent(level, source, 0, 0);
        };
        BiConsumer<Boolean, Boolean> expect = (first, second) -> helper.assertTrue(
                ear.getBlockState().getValue(BlockArcaneEar.ENABLED) == first && toggle.getBlockState().getValue(BlockArcaneEar.ENABLED) == second,
                "ears: " + ear.getBlockState() + " " + toggle.getBlockState());
        helper.setBlock(TABLE.offset(3, 0, 0), Blocks.STONE); // for the bass drum
        helper.startSequence().thenExecute(() -> {
            helper.assertValueEqual(ear.tone, NoteBlockInstrument.BASEDRUM.ordinal(), "tone of stone");
            play.accept(NoteBlockInstrument.BASEDRUM, 1);
        }).thenIdle(3).thenExecute(() -> {
            expect.accept(false, false);
            play.accept(NoteBlockInstrument.BASEDRUM, 0);
        }).thenWaitUntil(() -> expect.accept(true, true)).thenExecute(() ->
            helper.assertValueEqual(level.getSignal(helper.absolutePos(TABLE), Direction.UP), 15, "signal through the stone")
        ).thenWaitUntil(() -> expect.accept(false, true)).thenExecute(() ->
            play.accept(NoteBlockInstrument.BASEDRUM, 0)
        ).thenWaitUntil(() -> expect.accept(true, false)).thenExecute(() -> {
            clickFromAbove(helper, TABLE.above(), 0.5, 0.5);
            helper.assertValueEqual(ear.note, 1, "next note");
        }).thenWaitUntil(() -> expect.accept(false, false)).thenExecute(() ->
            play.accept(NoteBlockInstrument.BASEDRUM, 1)
        ).thenWaitUntil(() -> expect.accept(true, false)).thenExecute(() -> {
            helper.setBlock(TABLE, Blocks.AIR);
            helper.assertBlockNotPresent(ModBlocks.ARCANE_EAR.get(), TABLE.above());
            helper.setBlock(TABLE.south(3), Blocks.GLASS);
            helper.assertValueEqual(toggle.tone, NoteBlockInstrument.HAT.ordinal(), "tone of glass");
            clearItems(helper);
        }).thenSucceed();
    }

    private static void dioptra(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        TileDioptra tile = device(helper, TABLE, ModBlocks.DIOPTRA.get(), Direction.UP, TileDioptra.class);
        int centre = TileDioptra.SIZE / 2 * (TileDioptra.SIZE + 1);
        setVis(helper, 250);
        AuraHelper.drainVis(level, pos.east(16), Float.MAX_VALUE, false);
        setFlux(helper, 100.0F);
        runDevices(helper, 20);
        helper.assertValueEqual(tile.getGrid()[centre], 32, "half of the most vis");
        helper.assertValueEqual(tile.getGrid()[centre + 1], 0, "nothing in the east");
        helper.assertValueEqual(level.getBlockState(pos).getAnalogOutputSignal(level, pos, Direction.UP), 8, "signal");
        clickFromAbove(helper, TABLE, 0.5, 0.5);
        runDevices(helper, 20);
        helper.assertValueEqual(tile.getGrid()[centre], 12, "flux");
        helper.assertValueEqual(level.getBlockState(pos).getAnalogOutputSignal(level, pos, Direction.UP), 3, "signal of the flux");
        setFlux(helper, 0.0F);
        helper.succeed();
    }

    private static void patternCrafter(GameTestHelper helper) {
        TilePatternCrafter tile = device(helper, TABLE, ModBlocks.PATTERN_CRAFTER.get(), Direction.UP, TilePatternCrafter.class);
        helper.setBlock(TABLE.above(), Blocks.CHEST);
        helper.setBlock(TABLE.below(), Blocks.CHEST);
        ChestBlockEntity above = helper.getBlockEntity(TABLE.above(), ChestBlockEntity.class);
        ChestBlockEntity below = helper.getBlockEntity(TABLE.below(), ChestBlockEntity.class);
        above.setItem(0, new ItemStack(Items.IRON_NUGGET, 7));
        above.setItem(1, new ItemStack(Items.IRON_NUGGET, 3));
        setVis(helper, 0);
        runDevices(helper, 20);
        helper.assertTrue(below.isEmpty(), "needs vis");
        setVis(helper, 5);
        runDevices(helper, 40);
        assertStack(helper, below.getItem(0), Items.IRON_INGOT, 1, "nine nuggets");
        helper.assertValueEqual(above.countItem(Items.IRON_NUGGET), 1, "nuggets left");
        helper.assertTrue(clickFromAbove(helper, TABLE, 0.5, 0.25) == InteractionResult.PASS, "beside the lever");
        for (int i = 0; i < 4; i++) {
            clickFromAbove(helper, TABLE, 0.5, 13.0 / 16.0);
        }
        helper.assertValueEqual(tile.type, 4, "two by two");
        above.setItem(0, new ItemStack(Items.HONEY_BOTTLE, 8));
        helper.setBlock(TABLE.east(), Blocks.REDSTONE_BLOCK);
        runDevices(helper, 20);
        helper.assertValueEqual(below.countItem(Items.HONEY_BLOCK), 0, "stopped by redstone");
        helper.setBlock(TABLE.east(), Blocks.AIR);
        runDevices(helper, 20);
        helper.assertTrue(below.countItem(Items.HONEY_BLOCK) == 1 && below.countItem(Items.GLASS_BOTTLE) == 4, "honey and its bottles");
        for (int slot = 0; slot < below.getContainerSize(); slot++) {
            below.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        runDevices(helper, 20);
        helper.assertValueEqual(above.countItem(Items.HONEY_BOTTLE), 4, "nothing used up when there is no room");
        above.clearContent();
        below.clearContent();
        helper.succeed();
    }

    private static void everfullUrn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TileWaterJug tile = device(helper, TABLE, ModBlocks.EVERFULL_URN.get(), Direction.UP, TileWaterJug.class);
        setVis(helper, 20);
        runDevices(helper, 55);
        helper.assertTrue(tile.isFull(), "water " + tile.getWater());
        assertClose(helper, AuraHelper.getVis(level, helper.absolutePos(TABLE)), 19.0, "one vis");
        ServerPlayer player = player(helper);
        use(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(player.getMainHandItem().is(Items.POTION), "a bottle of water");
        helper.assertValueEqual(tile.getWater(), 667, "a third less");
        runDevices(helper, 25);
        use(helper, player, new ItemStack(Items.BUCKET));
        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET) && tile.getWater() == 0, "a bucket of water");

        helper.setBlock(TABLE.offset(2, 0, 1), Blocks.CAULDRON);
        TileCrucible crucible = device(helper, TABLE.offset(-2, 1, 0), ModBlocks.CRUCIBLE.get(), Direction.UP, TileCrucible.class);
        runDevices(helper, 1000);
        helper.assertBlockProperty(TABLE.offset(2, 0, 1), LayeredCauldronBlock.LEVEL, 3);
        helper.assertValueEqual(crucible.getWater(), TileCrucible.CAPACITY, "water in the crucible");
        helper.assertTrue(tile.isFull(), "full again");
        helper.succeed();
    }

    private static void tripleMeatTreat(GameTestHelper helper) {
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack beef = new ItemStack(ModItems.CHUNK_BEEF.get());
        ItemStack fish = new ItemStack(ModItems.CHUNK_FISH.get());
        ItemStack pork = new ItemStack(ModItems.CHUNK_PORK.get());
        assertStack(helper, craft(helper, beef, sugar, fish, pork), ModItems.TRIPLE_MEAT_TREAT.get(), 1, "three kinds of meat");
        helper.assertTrue(craft(helper, beef, sugar, fish, beef).isEmpty(), "two kinds of meat");
        helper.assertTrue(craft(helper, beef, sugar, fish).isEmpty(), "too little meat");
        helper.succeed();
    }

    /** A stone floor in cleared air, high above the test. */
    private static BlockPos fluidFloor(GameTestHelper helper) {
        return fluidFloor(helper, Blocks.STONE);
    }

    private static BlockPos fluidFloor(GameTestHelper helper, Block floor) {
        BlockPos centre = helper.absolutePos(TABLE.above(6));
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-7, -2, -7), centre.offset(7, 1, 7))) {
            helper.getLevel().setBlock(p, (p.getY() < centre.getY() ? floor : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return centre;
    }

    /** What is left of the source at 0, 1, 2... blocks to the east. */
    private static List<Integer> flow(ServerLevel level, BlockPos source, Block fluid) {
        return IntStream.range(0, 6).mapToObj(x -> level.getBlockState(source.east(x)))
                .map(state -> state.is(fluid) ? state.getFluidState().getAmount() : 0).toList();
    }

    /** Liquid death gets 3 blocks far, lies on water, and dries up without its source. */
    private static void fluidFlows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Block death = ModBlocks.LIQUID_DEATH.get();
        for (int x = -1; x <= 1; x++) {
            level.setBlock(centre.offset(x, -1, 0), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlockAndUpdate(centre.south(), Blocks.TORCH.defaultBlockState());
        level.setBlockAndUpdate(centre, death.defaultBlockState());
        helper.startSequence().thenIdle(60).thenExecute(() -> {
            helper.assertValueEqual(flow(level, centre, death), List.of(8, 6, 4, 2, 0, 0), "liquid death");
            helper.assertTrue(level.getBlockState(centre.south()).is(death), "washes a torch away");
            helper.assertTrue(level.getBlockState(centre.below()).is(Blocks.WATER) && level.getBlockState(centre.below().east()).is(Blocks.WATER),
                    "the water stays");
            level.setBlockAndUpdate(centre, Blocks.AIR.defaultBlockState());
        }).thenIdle(80).thenExecute(() -> {
            helper.assertValueEqual(flow(level, centre, death), List.of(0, 0, 0, 0, 0, 0), "dried up");
            level.setBlockAndUpdate(centre, ModBlocks.PURIFYING_FLUID.get().defaultBlockState());
        }).thenIdle(50).thenExecute(() -> {
            helper.assertValueEqual(flow(level, centre, ModBlocks.PURIFYING_FLUID.get()), List.of(8, 7, 6, 5, 4, 3), "purifying fluid");
            fluidFloor(helper, Blocks.AIR);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0)).forEach(Entity::discard);
        }).thenSucceed();
    }

    private static void inside(ServerLevel level, BlockPos pos, Entity entity) {
        level.getBlockState(pos).entityInside(level, pos, entity, InsideBlockEffectApplier.NOOP, true);
    }

    private static void liquidDeath(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = fluidFloor(helper);
        level.setBlock(pos, ModBlocks.LIQUID_DEATH.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        Cow cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(Vec3.atBottomCenterOf(pos));
        level.addFreshEntity(cow);
        cow.setDeltaMovement(1.0, -1.0, 0.5);
        cow.getFluidInteraction().update(cow, type -> true);
        helper.assertTrue(!cow.isInLiquid() && !cow.isInFluidType(), "nobody swims in it");
        inside(level, pos, cow);
        helper.assertTrue(cow.getDeltaMovement().equals(new Vec3(0.5, -1.0, 0.25)), "slowed down: " + cow.getDeltaMovement());
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), 5.0, "damage of a source");
        cow.setHealth(1.0F);
        cow.invulnerableTime = 0;
        inside(level, pos, cow);
        List<ItemStack> crystals = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0)).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(ModItems.CRYSTAL_ESSENCE)).toList();
        AspectList aspects = AspectHelper.getEntityAspects(cow);
        helper.assertTrue(!crystals.isEmpty() && crystals.size() <= 1 + aspects.visSize() / 10 && crystals.stream()
                .allMatch(stack -> aspects.getAmount(stack.get(ModDataComponents.ASPECTS).getAspects()[0]) > 0), "crystals of the cow: " + crystals);
        fluidFloor(helper, Blocks.AIR);
        clearItems(helper);
        helper.succeed();
    }

    private static void purifyingBath(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = fluidFloor(helper);
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        ItemEntity salts = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, new ItemStack(ModItems.BATH_SALTS.get()), 0.0, 0.0, 0.0);
        helper.assertValueEqual(salts.lifespan, 200, "bath salts dissolve soon");
        salts.lifespan = 2;
        for (int i = 0; i < 4; i++) {
            salts.tick();
        }
        helper.assertTrue(salts.isRemoved() && level.getBlockState(pos).is(ModBlocks.PURIFYING_FLUID), "water becomes " + level.getBlockState(pos));

        ServerPlayer player = novice(helper);
        player.setPos(Vec3.atBottomCenterOf(pos));
        WarpEvents.addWarp(player, WarpType.PERMANENT, 100);
        WarpEvents.addWarp(player, WarpType.NORMAL, 10);
        WarpEvents.addWarp(player, WarpType.TEMPORARY, 4);
        inside(level, pos, player);
        helper.assertValueEqual(player.getEffect(ModMobEffects.WARP_WARD).getDuration(), 20_000, "200000 / sqrt(100)");
        helper.assertTrue(level.getBlockState(pos).isAir(), "used up");
        level.setBlock(pos, ModBlocks.PURIFYING_FLUID.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        inside(level, pos, player);
        helper.assertTrue(level.getBlockState(pos).is(ModBlocks.PURIFYING_FLUID), "not needed twice");

        ItemStack soap = new ItemStack(ModItems.SANITY_SOAP.get(), 2);
        soap.releaseUsing(level, player, 5);
        helper.assertValueEqual(ThaumcraftCapabilities.getWarp(player).get(WarpType.NORMAL), 10, "too short");
        soap.releaseUsing(level, player, 4);
        helper.assertValueEqual(ThaumcraftCapabilities.getWarp(player).get(WarpType.NORMAL), 7, "1, the ward and the bath");
        helper.assertValueEqual(ThaumcraftCapabilities.getWarp(player).get(WarpType.TEMPORARY), 0, "all of the temporary warp");
        helper.assertValueEqual(soap.getCount(), 1, "soap");
        fluidFloor(helper, Blocks.AIR);
        helper.succeed();
    }

    private static void spa(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = fluidFloor(helper).below();
        level.setBlock(pos, ModBlocks.SPA.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        TileSpa spa = (TileSpa) level.getBlockEntity(pos);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        level.getBlockState(pos).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET) && spa.tank.getAmountAsInt(0) == 1000, "a bucket of water");
        spa.tank.set(0, FluidResource.of(Fluids.WATER), 4000);
        ResourceHandler<ItemResource> side = level.getCapability(Capabilities.Item.BLOCK, pos, Direction.NORTH);
        helper.assertValueEqual(side.size(), 1, "slot from the side");
        helper.assertValueEqual(level.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP).size(), 0, "no slot from above");
        helper.assertTrue(!spa.canPlaceItem(0, new ItemStack(Items.SUGAR)), "only bath salts");
        spa.setTheItem(new ItemStack(ModItems.BATH_SALTS.get(), 3));
        Block pure = ModBlocks.PURIFYING_FLUID.get();
        for (int bath = 1; bath <= 3; bath++) {
            for (int i = 0; i < 40; i++) {
                tick(level, spa);
            }
            long sources = BlockPos.betweenClosedStream(pos.offset(-2, 1, -2), pos.offset(2, 1, 2)).map(level::getBlockState)
                    .filter(state -> state.is(pure) && state.getFluidState().isSource()).count();
            helper.assertValueEqual(sources, (long) bath, "sources");
        }
        helper.assertTrue(level.getBlockState(pos.above()).is(pure) && spa.getTheItem().isEmpty() && spa.tank.getAmountAsInt(0) == 1000, "used up");
        fluidFloor(helper);
        level.setBlock(pos, ModBlocks.SPA.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        TileSpa plain = (TileSpa) level.getBlockEntity(pos);
        plain.tank.set(0, FluidResource.of(Fluids.LAVA), 1000);
        new ContainerSpa(1, player.getInventory(), plain).clickMenuButton(player, ContainerSpa.BUTTON_MIX);
        level.setBlockAndUpdate(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int i = 0; i < 40; i++) {
            tick(level, plain);
        }
        helper.assertTrue(level.getBlockState(pos.above()).isAir(), "stopped by redstone");
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < 40; i++) {
            tick(level, plain);
        }
        helper.assertTrue(level.getBlockState(pos.above()).is(Blocks.LAVA) && plain.tank.getResource(0).isEmpty(), "the fluid as it is");
        fluidFloor(helper, Blocks.AIR);
        helper.succeed();
    }

    private static void potionSprayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        helper.assertValueEqual(ThaumcraftCraftingManager.getObjectTags(water), new AspectList().add(Aspect.WATER, 10), "water bottle");
        // sugar, nether wart and 3 alkimia for each, of which a third is left
        AspectList reagents = new AspectList().add(AspectHelper.getObjectAspects(new ItemStack(Items.SUGAR)))
                .add(AspectHelper.getObjectAspects(new ItemStack(Items.NETHER_WART))).add(Aspect.ALCHEMY, 6);
        AspectList expected = new AspectList();
        for (Aspect aspect : reagents.getAspects()) {
            expected.add(aspect, reagents.getAmount(aspect) - (int) (reagents.getAmount(aspect) * 0.66));
        }
        ItemStack swiftness = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SWIFTNESS);
        helper.assertValueEqual(ThaumcraftCraftingManager.getObjectTags(swiftness), expected.copy().add(Aspect.ENERGY, 5), "splash potion of swiftness");

        helper.setBlock(TABLE.north(), Blocks.REDSTONE_BLOCK);
        TilePotionSprayer tile = device(helper, TABLE, ModBlocks.POTION_SPRAYER.get(), Direction.UP, TilePotionSprayer.class);
        helper.setBlock(TABLE.north(), Blocks.AIR);
        helper.assertTrue(!tile.canPlaceItem(0, water) && tile.canPlaceItem(0, swiftness), "potions only");
        tile.setItem(0, swiftness);
        helper.assertValueEqual(tile.recipe, expected, "essentia for a copy");
        helper.assertValueEqual(tile.addEssentia(Aspect.VOID, 1, Direction.EAST), 0, "nothing that it does not need");
        for (Aspect aspect : expected.getAspects()) {
            helper.assertValueEqual(tile.addEssentia(aspect, 50, Direction.EAST), expected.getAmount(aspect), "essentia taken");
        }
        for (int i = 0; i < 5; i++) {
            tick(level, tile);
        }
        helper.assertTrue(tile.charges == 1 && tile.recipeProgress.size() == 0, "charges: " + tile.charges);
        Cow cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(Vec3.atBottomCenterOf(helper.absolutePos(TABLE.above(2))));
        level.addFreshEntity(cow);
        for (int i = 0; i < 6; i++) {
            tick(level, tile);
        }
        helper.assertTrue(tile.charges == 1 && !cow.hasEffect(MobEffects.SPEED), "waits for redstone");
        helper.setBlock(TABLE.north(), Blocks.REDSTONE_BLOCK);
        for (int i = 0; i < 6; i++) {
            tick(level, tile);
        }
        helper.assertTrue(tile.charges == 0 && cow.hasEffect(MobEffects.SPEED), "sprayed");
        helper.assertValueEqual(cow.getEffect(MobEffects.SPEED).getDuration(), 3600, "as long as the potion");
        cow.discard();
        tile.setItem(0, ItemStack.EMPTY);
        helper.assertTrue(tile.recipe.size() == 0, "nothing to copy");
        helper.succeed();
    }

    /** Ticks an entity here and now, so that nothing of the taint is left when the other tests go on. */
    private static void run(Entity entity, int ticks) {
        for (int i = 0; i < ticks && !entity.isRemoved(); i++) {
            entity.tickCount++;
            entity.tick();
        }
    }

    private static <T extends Entity> T spawn(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T entity = type.create(level, EntitySpawnReason.COMMAND);
        entity.setPos(Vec3.atBottomCenterOf(pos));
        level.addFreshEntity(entity);
        return entity;
    }

    /** Takes away the floor and all that came to life on it. */
    private static void clearTaint(GameTestHelper helper) {
        BlockPos centre = fluidFloor(helper, Blocks.AIR);
        helper.getLevel().getEntities((Entity) null, new AABB(centre).inflate(12.0), e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    private static int count(ServerLevel level, BlockPos centre, Block block) {
        return (int) BlockPos.betweenClosedStream(centre.offset(-7, -2, -7), centre.offset(7, 1, 7))
                .filter(p -> level.getBlockState(p).is(block)).count();
    }

    private static void taintSpreads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos soil = centre.offset(4, -1, 0), log = centre.offset(-4, -1, 0), leaves = centre.offset(0, -1, 4), bricks = centre.offset(0, -1, -4);
        level.setBlockAndUpdate(soil, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(leaves, Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(bricks, Blocks.OBSIDIAN.defaultBlockState());
        Runnable spread = () -> {
            for (BlockPos p : List.of(centre, soil.above(), log.above(), leaves.above(), bricks.above())) {
                for (int i = 0; i < 2000; i++) {
                    TaintHelper.spreadFibres(level, p, true);
                }
            }
        };
        spread.run();
        helper.assertValueEqual(count(level, centre, ModBlocks.TAINT_FIBRE.get()), 0, "fibres without a seed");

        EntityTaintSeed seed = spawn(level, ModEntities.TAINT_SEED.get(), centre.above());
        TaintHelper.addTaintSeed(level, seed.blockPosition());
        spread.run();
        // most have let go again: what they lay on is taint by now
        helper.assertTrue(count(level, centre, ModBlocks.TAINT_FIBRE.get()) > 0, "fibres");
        helper.assertTrue(level.getBlockState(soil).is(ModBlocks.TAINT_SOIL), "dirt: " + level.getBlockState(soil));
        helper.assertTrue(level.getBlockState(centre.below()).is(ModBlocks.TAINT_ROCK), "stone: " + level.getBlockState(centre.below()));
        helper.assertValueEqual(level.getBlockState(log), ModBlocks.TAINT_LOG.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X), "a log keeps its axis");
        helper.assertTrue(TaintHelper.isTaint(level.getBlockState(leaves)), "leaves: " + level.getBlockState(leaves));
        helper.assertTrue(level.getBlockState(bricks).is(Blocks.OBSIDIAN), "too hard");

        // what is left of it without a seed
        seed.discard();
        for (int i = 0; i < 400; i++) {
            for (BlockPos p : List.of(soil, log, centre.below(), centre)) {
                level.getBlockState(p).randomTick(level, p, level.getRandom());
            }
        }
        helper.assertTrue(level.getBlockState(soil).is(Blocks.DIRT), "soil dies: " + level.getBlockState(soil));
        helper.assertTrue(level.getBlockState(centre.below()).is(ModBlocks.STONE_POROUS), "rock dies: " + level.getBlockState(centre.below()));
        helper.assertTrue(!TaintHelper.isTaint(level.getBlockState(centre)), "fibres die: " + level.getBlockState(centre));
        clearTaint(helper);
        helper.succeed();
    }

    private static void taintFibres(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Block fibre = ModBlocks.TAINT_FIBRE.get();
        int grown = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-7, 0, -7), centre.offset(7, 0, 7))) {
            BlockState state = BlockTaintFibre.stateAt(level, p);
            helper.assertTrue(state.getValue(BlockStateProperties.DOWN) && !state.getValue(BlockStateProperties.UP), "lies on the floor: " + state);
            helper.assertValueEqual(BlockTaintFibre.stateAt(level, p), state, "the same growth in the same place");
            grown += state.getValue(BlockTaintFibre.GROWTH) > 0 ? 1 : 0;
        }
        helper.assertTrue(grown > 10 && grown < 60, "one in seven has a growth, of 225: " + grown);

        level.setBlockAndUpdate(centre, BlockTaintFibre.stateAt(level, centre).setValue(BlockTaintFibre.GROWTH, 0));
        level.removeBlock(centre.below(), false);
        helper.assertTrue(level.getBlockState(centre).isAir(), "nothing to hold on to");

        level.setBlockAndUpdate(centre.below(), Blocks.STONE.defaultBlockState());
        clearItems(helper);
        ItemStack shears = new ItemStack(Items.SHEARS);
        float flux = AuraHelper.getFlux(level, centre);
        for (int i = 0; i < 100; i++) {
            fibre.defaultBlockState().setValue(BlockTaintFibre.GROWTH, 3).spawnAfterBreak(level, centre, shears, true);
        }
        AuraHelper.drainFlux(level, centre, AuraHelper.getFlux(level, centre) - flux, false);
        int crystals = vitium(level, centre);
        helper.assertTrue(crystals > 5 && crystals < 40, "a crystal in one of five caps, of 100: " + crystals);
        clearTaint(helper);
        helper.succeed();
    }

    /** Crystals of flux that lie around. */
    private static int vitium(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(12.0)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(ModItems.CRYSTAL_ESSENCE) && s.get(ModDataComponents.ASPECTS).getAmount(Aspect.FLUX) == 1)
                .mapToInt(ItemStack::getCount).sum();
    }

    private static void taintCrustFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityTaintSeed seed = spawn(level, ModEntities.TAINT_SEED.get(), centre.offset(5, 0, 5));
        TaintHelper.addTaintSeed(level, seed.blockPosition());
        BlockPos high = centre.above(4);
        level.setBlockAndUpdate(high, ModBlocks.TAINT_CRUST.get().defaultBlockState());
        level.getBlockState(high).randomTick(level, high, level.getRandom());
        for (EntityFallingTaint falling : level.getEntitiesOfClass(EntityFallingTaint.class, new AABB(high).inflate(1.0))) {
            run(falling, 60);
            helper.assertTrue(falling.isRemoved(), "still falling at " + falling.position());
        }
        helper.assertTrue(level.getBlockState(high).isAir(), "left its place");
        helper.assertTrue(level.getBlockState(centre).is(ModBlocks.TAINT_CRUST), "landed: " + level.getBlockState(centre));

        level.setBlockAndUpdate(high, ModBlocks.TAINT_CRUST.get().defaultBlockState());
        level.setBlockAndUpdate(high.below().east(), Blocks.OAK_LOG.defaultBlockState());
        level.getBlockState(high).randomTick(level, high, level.getRandom());
        helper.assertTrue(level.getBlockState(high).is(ModBlocks.TAINT_CRUST), "a log holds it up");
        level.removeBlock(high, false);
        level.removeBlock(high.below().east(), false);
        clearTaint(helper);
        helper.succeed();
    }

    private static void fluxGoo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockState goo = ModBlocks.FLUX_GOO.get().defaultBlockState();
        float flux = AuraHelper.getFlux(level, centre);
        int flowed = 0;
        for (int i = 0; i < 50; i++) {
            fluidFloor(helper);
            level.setBlockAndUpdate(centre, goo);
            goo.tick(level, centre, level.getRandom());
            int parts = BlockPos.betweenClosedStream(centre.offset(-1, 0, -1), centre.offset(1, 0, 1)).map(level::getBlockState)
                    .filter(s -> s.is(goo.getBlock())).mapToInt(s -> s.getValue(BlockFluxGoo.LEVEL) + 1).sum();
            int places = count(level, centre, goo.getBlock());
            flowed += places == 5 ? 1 : 0;
            helper.assertTrue(places == 5 && parts == 8 || places == 1 && parts == 7 || places == 0 && parts == 0,
                    "flows apart, dries or comes alive: " + parts + " parts in " + places);
        }
        helper.assertTrue(flowed > 20, "flowed: " + flowed);
        level.setBlockAndUpdate(centre, BlockFluxGoo.ofParts(1));
        for (int i = 0; i < 200 && level.getBlockState(centre).is(goo.getBlock()); i++) {
            level.getBlockState(centre).tick(level, centre, level.getRandom());
        }
        helper.assertTrue(!level.getBlockState(centre).is(goo.getBlock()), "the last part dries up");
        fluidFloor(helper);
        level.getEntitiesOfClass(EntityThaumicSlime.class, new AABB(centre).inflate(3.0)).forEach(Entity::discard);

        Cow cow = spawn(level, EntityType.COW, centre);
        for (int i = 0; i < 400 && level.isEmptyBlock(centre); i++) {
            WarpPotion.thaumarhia(level, cow, 0);
        }
        helper.assertValueEqual(level.getBlockState(centre), goo, "left by thaumarhia");
        inside(level, centre, cow);
        MobEffectInstance exhaust = cow.getEffect(ModMobEffects.VIS_EXHAUST);
        helper.assertTrue(exhaust != null && exhaust.getAmplifier() == 2 && exhaust.getDuration() == 600, "exhausts: " + exhaust);
        cow.discard();
        EntityThaumicSlime slime = spawn(level, ModEntities.THAUM_SLIME.get(), centre);
        slime.setSize(1, true);
        for (int i = 0; i < 60; i++) {
            inside(level, centre, slime);
        }
        BlockState left = level.getBlockState(centre);
        helper.assertTrue(slime.getSize() > 2 && slime.getSize() - 1 == 7 - left.getValue(BlockFluxGoo.LEVEL),
                "a slime of " + slime.getSize() + " ate of " + left);
        slime.discard();

        for (int i = 0; i < 600; i++) {
            level.setBlock(centre, goo, Block.UPDATE_CLIENTS);
            goo.randomTick(level, centre, level.getRandom());
        }
        AuraHelper.drainFlux(level, centre, AuraHelper.getFlux(level, centre) - flux, false);
        List<EntityThaumicSlime> born = level.getEntitiesOfClass(EntityThaumicSlime.class, new AABB(centre).inflate(3.0));
        helper.assertTrue(!born.isEmpty() && born.stream().allMatch(s -> s.getSize() == 2), "slimes from full goo: " + born.size());
        clearTaint(helper);
        helper.succeed();
    }

    private static void taintSeed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityTaintSeed seed = spawn(level, ModEntities.TAINT_SEED_PRIME.get(), centre);
        helper.assertTrue(!seed.checkSpawnRules(level, EntitySpawnReason.MOB_SUMMONED), "one seed is enough");
        seed.boost = 100;
        BlockPos prey = centre.offset(5, 0, 0);
        level.setBlockAndUpdate(prey.below(), ModBlocks.TAINT_ROCK.get().defaultBlockState());
        Cow cow = spawn(level, EntityType.COW, prey);
        seed.setTarget(cow);
        run(seed, 20);
        helper.assertTrue(TaintHelper.isNearTaintSeed(level, centre), "known to the taint");
        helper.assertValueEqual(seed.boost, 80, "boost");
        helper.assertTrue(seed.position().distanceTo(Vec3.atBottomCenterOf(centre)) < 0.1, "does not walk");
        MobEffectInstance taint = cow.getEffect(ModMobEffects.FLUX_TAINT);
        helper.assertTrue(taint != null && taint.getAmplifier() == 1, "poisons who is near: " + taint);
        List<EntityTaintacleSmall> small = level.getEntitiesOfClass(EntityTaintacleSmall.class, new AABB(prey).inflate(3.0));
        helper.assertValueEqual(small.size(), 1, "tentacles at a target on taint");
        helper.assertTrue(!seed.canAttack(small.getFirst()) && seed.isAlliedTo(small.getFirst()), "no quarrel within the taint");
        run(small.getFirst(), 201 + 20);
        helper.assertTrue(small.getFirst().isDeadOrDying(), "lasts ten seconds");
        for (int i = 0; i < 200 && count(level, centre, ModBlocks.TAINT_FIBRE.get()) == 0; i++) { // most of its tries end in the air
            seed.boost = 1;
            run(seed, 1);
        }
        helper.assertTrue(count(level, centre, ModBlocks.TAINT_FIBRE.get()) > 0, "spreads fibres");

        EntityTaintacle tentacle = spawn(level, ModEntities.TAINTACLE.get(), centre.offset(-5, 0, 0));
        BlockPos under = tentacle.blockPosition().below();
        fluidFloor(helper);
        run(tentacle, 20);
        assertClose(helper, tentacle.getMaxHealth() - tentacle.getHealth(), 1.0, "withers off the taint");
        level.setBlockAndUpdate(under, ModBlocks.TAINT_ROCK.get().defaultBlockState());
        run(tentacle, 20);
        // walking on the taint may even heal it
        helper.assertTrue(tentacle.getMaxHealth() - tentacle.getHealth() <= 1.0F, "lives on the taint");
        clearTaint(helper);
        helper.succeed();
    }

    private static void taintCreatures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityTaintCrawler crawler = spawn(level, ModEntities.TAINT_CRAWLER.get(), centre);
        run(crawler, 40);
        helper.assertValueEqual(count(level, centre, ModBlocks.TAINT_FIBRE.get()), 1, "the trail of a crawler");
        crawler.setHealth(4.0F);
        ModMobEffects.FLUX_TAINT.get().applyEffectTick(level, crawler, 0);
        assertClose(helper, crawler.getHealth(), 5.0, "taint heals its own");
        crawler.discard();

        Cow cow = spawn(level, EntityType.COW, centre);
        EntityTaintSwarm swarm = spawn(level, ModEntities.TAINT_SWARM.get(), centre);
        swarm.setTarget(cow);
        run(swarm, 3);
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), 2.0, "one sting");
        helper.assertTrue(cow.hasEffect(MobEffects.WEAKNESS) && cow.getDeltaMovement().horizontalDistance() < 0.01, "weakens, does not knock back");
        cow.discard();
        swarm.discard();

        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre.offset(6, 0, 0)));
        EntityThaumicSlime slime = spawn(level, ModEntities.THAUM_SLIME.get(), centre.offset(-4, 0, 0));
        slime.setSize(4, true);
        level.players().add(player);
        try {
            run(slime, 1);
            helper.assertValueEqual(slime.getSize(), 4, "takes aim");
            for (int i = 0; i < 120 && slime.getSize() == 4; i++) {
                slime.setPos(Vec3.atBottomCenterOf(centre.offset(-4, 0, 0)));
                run(slime, 1);
            }
        } finally {
            level.players().remove(player);
        }
        AABB around = new AABB(centre).inflate(10.0);
        helper.assertValueEqual(slime.getSize(), 3, "spits a part of itself");
        helper.assertValueEqual(level.getEntitiesOfClass(EntityThaumicSlime.class, around, s -> s.getSize() == 1).size(), 1, "the part");
        slime.setHealth(0.0F);
        slime.remove(Entity.RemovalReason.KILLED);
        helper.assertValueEqual(level.getEntitiesOfClass(EntityThaumicSlime.class, around, s -> s.getSize() == 1).size(), 4, "falls into as many as its size");
        clearTaint(helper);

        fluidFloor(helper);
        cow = spawn(level, EntityType.COW, centre.offset(2, 0, 0));
        for (int i = 0; i < 3; i++) {
            EntityBottleTaint bottle = new EntityBottleTaint(level, player, new ItemStack(ModItems.BOTTLE_TAINT.get()));
            bottle.setPos(Vec3.atBottomCenterOf(centre).add(0.0, 1.0, 0.0));
            bottle.setDeltaMovement(0.0, -0.5, 0.0);
            level.addFreshEntity(bottle);
            run(bottle, 20);
            helper.assertTrue(bottle.isRemoved(), "breaks");
        }
        helper.assertTrue(cow.hasEffect(ModMobEffects.FLUX_TAINT) && count(level, centre, ModBlocks.FLUX_GOO.get()) > 0, "taints and splashes");
        clearTaint(helper);
        helper.succeed();
    }

    private static void taintDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ItemStack hand = ItemStack.EMPTY, silk = new ItemStack(Items.DIAMOND_PICKAXE), fortune = silk.copy();
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        fortune.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
        for (Block block : List.of(ModBlocks.TAINT_CRUST.get(), ModBlocks.TAINT_SOIL.get(), ModBlocks.TAINT_ROCK.get(), ModBlocks.TAINT_GEYSER.get(),
                ModBlocks.TAINT_FEATURE.get(), ModBlocks.TAINT_LOG.get())) {
            List<ItemStack> whole = Block.getDrops(block.defaultBlockState(), level, centre, null, null, silk);
            helper.assertTrue(whole.size() == 1 && whole.getFirst().is(block.asItem()), "silk touch on " + block + ": " + whole);
            if (block != ModBlocks.TAINT_ROCK.get()) {
                helper.assertValueEqual(Block.getDrops(block.defaultBlockState(), level, centre, null, null, hand).size(),
                        block == ModBlocks.TAINT_LOG.get() ? 1 : 0, "drops of " + block);
            }
        }
        int crystals = 0;
        for (int i = 0; i < 1500; i++) {
            crystals += Block.getDrops(ModBlocks.TAINT_ROCK.get().defaultBlockState(), level, centre, null, null, fortune).size();
        }
        helper.assertTrue(crystals > 300 && crystals < 500, "4 of 15 with fortune III, of 1500: " + crystals);

        Map<EntityType<? extends Mob>, int[]> mobs = Map.of(ModEntities.TAINT_SEED.get(), new int[] {1, 1}, ModEntities.TAINT_SEED_PRIME.get(), new int[] {1, 3},
                ModEntities.TAINTACLE.get(), new int[] {1, 1}, ModEntities.TAINTACLE_TINY.get(), new int[] {0, 0}, ModEntities.TAINT_CRAWLER.get(), new int[] {0, 1},
                ModEntities.TAINT_SWARM.get(), new int[] {0, 1}, ModEntities.THAUM_SLIME.get(), new int[] {1, 1});
        mobs.forEach((type, range) -> {
            clearItems(helper);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0)).forEach(Entity::discard);
            Mob mob = spawn(level, type, centre);
            mob.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
            int found = vitium(level, centre);
            helper.assertTrue(mob.isDeadOrDying() && found >= range[0] && found <= range[1], "crystals of " + type + ": " + found);
            mob.discard();
        });

        int eggs = 0;
        for (var entry : ModItems.ITEMS.getEntries()) {
            if (entry.get() instanceof SpawnEggItem) {
                eggs++;
                ItemStack egg = new ItemStack(entry.get());
                EntityType<?> type = SpawnEggItem.getType(egg);
                helper.assertValueEqual(egg.getHoverName().getString(), "Spawn " + type.getDescription().getString(), "name of an egg");
                helper.assertTrue(AspectHelper.getEntityAspects(type.create(level, EntitySpawnReason.COMMAND)) != null || type == ModEntities.TAINT_CRAWLER.get()
                        || type == ModEntities.WISP.get() // a wisp picks its own in its first tick
                        || type == ModEntities.SPELL_BAT.get() // 1.12 forgot this one
                                || type == ModEntities.CULTIST_PORTAL_LESSER.get() || type == ModEntities.CULTIST_PORTAL_GREATER.get(), // and these
                        "aspects of " + type);
            }
        }
        helper.assertValueEqual(eggs, 24, "eggs");
        clearTaint(helper);
        helper.succeed();
    }

    private static void wisp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityWisp wisp = spawn(level, ModEntities.WISP.get(), centre.above());
        run(wisp, 1);
        helper.assertTrue(wisp.getAspect() != null, "it is of some aspect");
        wisp.setAspect(Aspect.FIRE);
        helper.assertValueEqual(AspectHelper.getEntityAspects(wisp), new AspectList().add(Aspect.FIRE, 5).add(Aspect.AURA, 5).add(Aspect.FLIGHT, 5), "aspects");
        Cow cow = spawn(level, EntityType.COW, centre.offset(5, 0, 0));
        wisp.hurtServer(level, level.damageSources().mobAttack(cow), 1.0F);
        helper.assertTrue(wisp.getTarget() == cow, "strikes back");
        int ticks = 0;
        while (cow.getHealth() == cow.getMaxHealth() && ticks++ < 1000) {
            run(wisp, 1);
        }
        helper.assertTrue(ticks >= 18, "takes its time: " + ticks);
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), 4.0, "zap of who stands still");
        clearItems(helper);
        wisp.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        List<ItemStack> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0)).stream().map(ItemEntity::getItem).toList();
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.CRYSTAL_ESSENCE)
                && drops.getFirst().get(ModDataComponents.ASPECTS).getAmount(Aspect.FIRE) == 1, "a crystal of its aspect: " + drops);
        clearTaint(helper);
        helper.succeed();
    }

    private static void fireBat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        level.setBlockAndUpdate(centre.above(2), Blocks.STONE.defaultBlockState());
        EntityFireBat bat = spawn(level, ModEntities.FIREBAT.get(), centre.above());
        run(bat, 5);
        helper.assertTrue(bat.isHanging(), "hangs from the roof");
        assertClose(helper, bat.getY(), centre.getY() + 1.1, "right under it");
        level.setBlockAndUpdate(centre.above(2), Blocks.AIR.defaultBlockState());
        run(bat, 1);
        helper.assertFalse(bat.isHanging(), "nothing to hang from");
        helper.assertFalse(bat.hurtServer(level, level.damageSources().lava(), 4.0F) || bat.hurtServer(level, level.damageSources().explosion(null, null), 4.0F), "fire and blasts");
        Cow cow = spawn(level, EntityType.COW, centre);
        float least = cow.getHealth();
        for (int i = 0; i < 5000 && !bat.isRemoved(); i++) {
            bat.setTarget(cow);
            run(bat, 1);
            least = Math.min(least, cow.getHealth());
            cow.setHealth(cow.getMaxHealth());
            cow.invulnerableTime = 0;
        }
        helper.assertTrue(least < cow.getMaxHealth(), "bites");
        helper.assertTrue(bat.isRemoved(), "blows itself up");
        helper.assertTrue(level.getBlockState(centre.below()).is(Blocks.STONE), "but no blocks");
        cow.discard();
        level.setBlockAndUpdate(centre, Blocks.WATER.defaultBlockState());
        EntityFireBat wet = spawn(level, ModEntities.FIREBAT.get(), centre);
        run(wet, 3);
        helper.assertTrue(wet.getHealth() < wet.getMaxHealth(), "water puts it out");
        clearTaint(helper);
        helper.succeed();
    }

    private static List<EntityMindSpider> mindSpiders(ServerLevel level, BlockPos centre) {
        return level.getEntitiesOfClass(EntityMindSpider.class, new AABB(centre).inflate(30.0));
    }

    private static void mindSpider(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre));
        Cow cow = spawn(level, EntityType.COW, centre);
        WarpEvents.event(player, 60, 10);
        List<EntityMindSpider> dreamt = mindSpiders(level, centre);
        helper.assertTrue(!dreamt.isEmpty() && dreamt.size() <= 10, "spiders: " + dreamt.size());
        for (EntityMindSpider spider : dreamt) {
            helper.assertTrue(spider.isHarmless() && spider.getViewer().equals(player.getScoreboardName()), "only in the head of the player");
            helper.assertFalse(spider.doHurtTarget(level, cow), "does not bite");
        }
        EntityMindSpider last = dreamt.getFirst();
        last.tickCount = 1200;
        run(last, 1);
        helper.assertTrue(last.isRemoved(), "gone after a minute");
        mindSpiders(level, centre).forEach(Entity::discard);
        WarpEvents.event(player, 92, 10);
        List<EntityMindSpider> real = mindSpiders(level, centre);
        helper.assertTrue(!real.isEmpty() && real.stream().allMatch(s -> !s.isHarmless() && s.getViewer().isEmpty() && s.doHurtTarget(level, cow) | true), "real ones");
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), 1.0, "a small bite");
        real.forEach(Entity::discard);
        clearTaint(helper);
        helper.succeed();
    }

    private static void angryZombies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        for (int i = 0; i < 100; i++) {
            spawn(level, ModEntities.BRAINY_ZOMBIE.get(), centre).hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        }
        int brains = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(ModItems.BRAIN)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(brains > 25 && brains < 75, "a brain in every other zombie, of 100: " + brains);
        EntityGiantBrainyZombie giant = spawn(level, ModEntities.GIANT_BRAINY_ZOMBIE.get(), centre);
        giant.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); // the sun would make it angry again
        helper.assertValueEqual(giant.getArmorValue(), 3, "armor");
        assertClose(helper, giant.getMaxHealth(), 60.0, "health");
        for (int i = 0; i < 15; i++) {
            giant.invulnerableTime = 0;
            giant.hurtServer(level, level.damageSources().generic(), 0.1F);
        }
        assertClose(helper, giant.getAnger(), 1.5, "anger");
        assertClose(helper, giant.getBbWidth(), 1.5, "width");
        assertClose(helper, giant.getEyeHeight(), 4.35, "eyes");
        run(giant, 1);
        assertClose(helper, giant.getAttributeValue(Attributes.ATTACK_DAMAGE), 7.0 + 0.498 * 5.0, "strength");
        run(giant, 400);
        helper.assertTrue(giant.getAnger() > 0.997F && giant.getAnger() <= 1.0F, "calms down to " + giant.getAnger());
        helper.assertTrue(Math.abs(giant.getBbWidth() - 1.2F) < 0.01F, "but stays big: " + giant.getBbWidth());
        clearTaint(helper);
        helper.succeed();
    }

    private static void pech(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(centre.offset(6, 0, 6)));
        EntityPech pech = spawn(level, ModEntities.PECH.get(), centre);
        EntityPech friend = spawn(level, ModEntities.PECH.get(), centre.offset(-5, 0, 0));
        helper.assertValueEqual(pech.getName().getString(), "Pech Forager", "name");
        pech.setPechType(EntityPech.MAGE);
        helper.assertValueEqual(pech.getName().getString(), "Pech Mage", "name of a mage");
        helper.assertValueEqual(AspectHelper.getEntityAspects(pech).getAmount(Aspect.AVERSION), 5, "aspects of a mage");
        helper.assertFalse(pech.checkSpawnRules(level, EntitySpawnReason.NATURAL), "no magic here");

        // what lies around goes into the pack, and something precious makes a friend
        ItemEntity dirt = new ItemEntity(level, centre.getX() + 4.5, centre.getY(), centre.getZ() + 0.5, new ItemStack(Items.DIRT, 7), 0.0, 0.0, 0.0);
        level.addFreshEntity(dirt);
        for (int i = 0; i < 1000 && !dirt.isRemoved(); i++) {
            run(pech, 1); // it may take a stroll first
        }
        helper.assertTrue(dirt.isRemoved() && pech.loot.countItem(Items.DIRT) == 7, "picks things up: " + pech.position());
        helper.assertValueEqual(pech.pickupItem(new ItemStack(Items.ENDER_PEARL, 2)).getCount(), 1, "pearls left");
        helper.assertTrue(pech.isTamed(), "tamed");

        for (int type = EntityPech.FORAGER; type <= EntityPech.STALKER; type++) {
            pech.setPechType(type);
            ContainerPech menu = new ContainerPech(1, player.getInventory(), pech);
            menu.getSlot(0).set(new ItemStack(Items.ENDER_PEARL, 16));
            int results = 0;
            for (int deal = 1; deal <= 10; deal++) {
                pech.setTamed(true);
                helper.assertTrue(menu.stillValid(player) && menu.canTrade(), "ready to trade");
                menu.clickMenuButton(player, ContainerPech.BUTTON_TRADE);
                helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 16 - deal, "one pearl a deal");
                for (int slot = 1; slot <= 4; slot++) {
                    results += menu.getSlot(slot).getItem().getCount();
                    if (deal < 10) {
                        menu.getSlot(slot).set(ItemStack.EMPTY);
                    }
                }
            }
            helper.assertTrue(results >= 10, "results of type " + type + ": " + results);
            clearItems(helper);
            menu.removed(player);
            List<ItemEntity> thrown = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0));
            helper.assertTrue(!thrown.isEmpty() && thrown.stream().allMatch(e -> e.getPersistentData().getBooleanOr("PechDrop", false)), "the rest is thrown out, marked");
            clearItems(helper);
        }

        Cow cow = spawn(level, EntityType.COW, centre.offset(0, 0, 6));
        pech.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        pech.performRangedAttack(cow, 1.0F);
        helper.assertValueEqual(level.getEntitiesOfClass(AbstractArrow.class, new AABB(centre).inflate(12.0)).size(), 1, "arrows");

        player.setInvulnerable(false); // a FakePlayer is, and mobs ignore whoever is
        pech.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
        for (EntityPech one : List.of(pech, friend)) {
            helper.assertTrue(one.getAnger() >= 400 && !one.isTamed() && one.getTarget() == player, "all of them are angry");
        }
        clearTaint(helper);
        clearItems(helper);
        helper.succeed();
    }

    private static void pechWand(GameTestHelper helper) {
        for (ServerPlayer player : List.of(novice(helper), player(helper))) {
            boolean knows = ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("BASEAUROMANCY");
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PECH_WAND.get()));
            ModItems.PECH_WAND.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(player.getMainHandItem().isEmpty(), knows, "used up by who can learn from it");
            helper.assertValueEqual(ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("FOCUSPECH"), knows, "opens a research");
        }
        helper.succeed();
    }

    private static double attribute(ItemStack stack, Holder<Attribute> attribute, EquipmentSlot slot) {
        double[] sum = {0.0};
        stack.forEachModifier(slot, (which, modifier) -> {
            if (which.is(attribute)) {
                sum[0] += modifier.amount();
            }
        });
        return sum[0];
    }

    private static ItemStack infused(Item item, Object... enchantments) {
        ItemStack stack = new ItemStack(item);
        for (int i = 0; i < enchantments.length; i += 2) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, (EnumInfusionEnchantment) enchantments[i], (int) enchantments[i + 1]);
        }
        return stack;
    }

    private static ServerPlayer digger(GameTestHelper helper, BlockPos at, ItemStack tool) {
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(at));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        return player;
    }

    private static int dropped(ServerLevel level, BlockPos centre, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(6.0)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void burrowing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        for (int y = 0; y < 5; y++) {
            level.setBlockAndUpdate(centre.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        ItemStack axe = infused(ModItems.ELEMENTAL_AXE.get(), EnumInfusionEnchantment.BURROWING, 1, EnumInfusionEnchantment.COLLECTOR, 1);
        ServerPlayer player = digger(helper, centre.offset(2, 0, 0), axe);
        player.gameMode.destroyBlock(centre);
        helper.assertTrue(level.getBlockState(centre).is(Blocks.OAK_LOG), "the log at hand stays");
        helper.assertTrue(level.isEmptyBlock(centre.above(4)), "the far end goes");
        helper.assertValueEqual(axe.getDamageValue(), 1, "wear");
        List<EntityFollowingItem> logs = level.getEntitiesOfClass(EntityFollowingItem.class, new AABB(centre).inflate(12.0));
        helper.assertTrue(logs.size() == 1 && logs.getFirst().getItem().is(Items.OAK_LOG), "the log follows: " + logs);
        for (int i = 0; i < 60; i++) {
            logs.getFirst().tickCount++;
            logs.getFirst().tick();
        }
        helper.assertTrue(logs.getFirst().distanceTo(player) < 2.0F, "it comes to the player: " + logs.getFirst().distanceTo(player));
        player.setShiftKeyDown(true);
        player.gameMode.destroyBlock(centre);
        helper.assertTrue(level.isEmptyBlock(centre) && level.getBlockState(centre.above()).is(Blocks.OAK_LOG), "not when sneaking");
        clearItems(helper);
        helper.succeed();
    }

    private static void destructiveAndRefining(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, -1, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.IRON_ORE.defaultBlockState()));
        level.setBlockAndUpdate(centre.offset(1, -1, 1), Blocks.BEDROCK.defaultBlockState());
        ItemStack crusher = infused(ModItems.PRIMAL_CRUSHER.get(), EnumInfusionEnchantment.DESTRUCTIVE, 1, EnumInfusionEnchantment.LAMPLIGHT, 1);
        ServerPlayer player = digger(helper, centre, crusher);
        player.gameMode.destroyBlock(centre.below());
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, -1, 1))) {
            helper.assertTrue(level.isEmptyBlock(pos) != (pos.getX() == centre.getX() + 1 && pos.getZ() == centre.getZ() + 1), "3x3 but the bedrock: " + pos);
        }
        helper.assertValueEqual(crusher.getDamageValue(), 8, "wear");
        helper.assertTrue(level.getBlockState(centre.offset(2, -1, 0)).is(Blocks.STONE), "no further");
        clearItems(helper);

        ItemStack pick = infused(ModItems.ELEMENTAL_PICK.get(), EnumInfusionEnchantment.REFINING, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        for (int i = 0; i < 100; i++) {
            level.setBlockAndUpdate(centre, Blocks.IRON_ORE.defaultBlockState());
            player.gameMode.destroyBlock(centre);
        }
        int clusters = dropped(level, centre, ModItems.CLUSTER_IRON.get());
        int raw = dropped(level, centre, Items.RAW_IRON);
        helper.assertTrue(clusters + raw == 100 && clusters > 40 && clusters < 85, "five in eight are clusters: " + clusters + " and " + raw);
        clearItems(helper);

        BlockState diamond = Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState();
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        int rare = 0;
        int rareSilk = 0;
        for (int i = 0; i < 2000; i++) {
            rare += (int) Block.getDrops(diamond, level, centre, null, null, new ItemStack(Items.DIAMOND_PICKAXE)).stream().filter(s -> s.is(ModItems.RARE_EARTH)).count();
            rareSilk += (int) Block.getDrops(diamond, level, centre, null, null, silk).stream().filter(s -> s.is(ModItems.RARE_EARTH)).count();
        }
        helper.assertTrue(rare > 50 && rare < 160 && rareSilk == 0, "rare earth in one of twenty: " + rare + ", silk " + rareSilk);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(level.getBlockState(centre.below()).is(ModBlocks.EFFECT_GLIMMER.get()) || level.getMaxLocalRawBrightness(centre.below()) >= 10, "a light in the dark");
            helper.succeed();
        });
    }

    private static void arcingAndEssence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ItemStack sword = infused(ModItems.ELEMENTAL_SWORD.get(), EnumInfusionEnchantment.ARCING, 2, EnumInfusionEnchantment.ESSENCE, 5);
        ServerPlayer player = digger(helper, centre.offset(-2, 0, 0), sword);
        player.getAttributes().addTransientAttributeModifiers(Multimaps.forMap(Map.of(Attributes.ATTACK_DAMAGE, new AttributeModifier(Identifier.withDefaultNamespace("test"), 6.0, AttributeModifier.Operation.ADD_VALUE))));
        List<Cow> cows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cows.add(spawn(level, EntityType.COW, centre.offset(i % 2, 0, i / 2)));
        }
        player.attack(cows.getFirst());
        long hurt = cows.stream().skip(1).filter(c -> c.getHealth() < c.getMaxHealth()).count();
        helper.assertValueEqual(hurt, 2L, "two more are hit");
        assertClose(helper, cows.stream().skip(1).mapToDouble(c -> c.getMaxHealth() - c.getHealth()).max().orElse(0), 3.5, "by half the damage");
        clearItems(helper);
        cows.get(3).hurtServer(level, level.damageSources().playerAttack(player), Float.MAX_VALUE);
        int crystals = dropped(level, centre, ModItems.CRYSTAL_ESSENCE.get());
        helper.assertTrue(crystals >= 1 && crystals <= 5, "its essence crystallizes: " + crystals);
        cows.forEach(Entity::discard);

        // the whirlwind
        Cow cow = spawn(level, EntityType.COW, centre);
        player.setDeltaMovement(0.0, -0.5, 0.0);
        sword.getItem().onUseTick(level, player, sword, 72000 - 20);
        helper.assertTrue(player.getDeltaMovement().y > -0.35 && cow.getDeltaMovement().x > 0.3, "lifts and pushes: " + player.getDeltaMovement() + cow.getDeltaMovement());
        cow.discard();
        clearItems(helper);
        helper.succeed();
    }

    private static void elementalWork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos floor = centre.below();
        ItemStack shovel = new ItemStack(ModItems.ELEMENTAL_SHOVEL.get());
        ServerPlayer player = digger(helper, centre.offset(3, 0, 0), shovel);
        level.setBlockAndUpdate(floor, Blocks.GRASS_BLOCK.defaultBlockState());
        player.getInventory().add(new ItemStack(Items.GRASS_BLOCK, 4));
        player.getInventory().add(new ItemStack(Items.DIRT, 4));
        BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false);
        helper.assertTrue(((IArchitect) shovel.getItem()).getArchitectBlocks(shovel, level, floor, Direction.UP, player).isEmpty(), "nothing shown");
        player.setShiftKeyDown(true);
        helper.assertValueEqual(((IArchitect) shovel.getItem()).getArchitectBlocks(shovel, level, floor, Direction.UP, player).size(), 9, "outlined when sneaking");
        shovel.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        helper.assertValueEqual(count(level, centre, Blocks.GRASS_BLOCK), 5, "one there, four laid");
        helper.assertValueEqual(count(level, centre, Blocks.DIRT), 4, "dirt for the rest");
        helper.assertValueEqual(shovel.getDamageValue(), 8, "wear");
        BlockPos.betweenClosed(centre.offset(-1, 0, -1), centre.offset(1, 0, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
        ItemElementalShovel.setOrientation(shovel, 1);
        helper.assertTrue(((IArchitect) shovel.getItem()).getArchitectBlocks(shovel, level, floor, Direction.UP, player).stream().anyMatch(p -> p.getY() == centre.getY() + 1), "turned upright");
        ItemElementalShovel.setOrientation(shovel, 3);
        helper.assertValueEqual(ItemElementalShovel.getOrientation(shovel), 0, "and back");

        ItemStack hoe = new ItemStack(ModItems.ELEMENTAL_HOE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        player.setShiftKeyDown(false);
        BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
        hoe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        helper.assertValueEqual(count(level, centre, Blocks.FARMLAND), 9, "tilled");
        level.setBlockAndUpdate(centre, Blocks.WHEAT.defaultBlockState());
        hoe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(centre), Direction.UP, centre, false)));
        helper.assertTrue(level.getBlockState(centre).getValue(CropBlock.AGE) > 0 && hoe.getDamageValue() == 12, "grown, wear " + hoe.getDamageValue());

        ItemEntity gem = new ItemEntity(level, centre.getX() - 3, centre.getY(), centre.getZ() + 0.5, new ItemStack(Items.EMERALD), 0.0, 0.0, 0.0);
        level.addFreshEntity(gem);
        ItemStack axe = new ItemStack(ModItems.ELEMENTAL_AXE.get());
        axe.getItem().onUseTick(level, player, axe, 100);
        assertClose(helper, gem.getDeltaMovement().x, 0.25, "drawn to the axe");

        ItemStack pick = infused(ModItems.ELEMENTAL_PICK.get(), EnumInfusionEnchantment.SOUNDING, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        player.setShiftKeyDown(true);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, floor, top);
        helper.assertValueEqual(pick.getDamageValue(), 5, "sounding wears");
        Cow cow = spawn(level, EntityType.COW, centre);
        pick.getItem().onLeftClickEntity(pick, player, cow);
        helper.assertTrue(cow.isOnFire(), "the pickaxe burns");
        cow.discard();
        clearItems(helper);
        helper.succeed();
    }

    private static void infusionEnchanting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = altar(helper, ModBlocks.PILLAR_ARCANE.get());
        TileInfusionMatrix tile = matrix(helper, centre);
        ((TilePedestal) level.getBlockEntity(centre)).setTheItem(new ItemStack(Items.IRON_PICKAXE));
        pedestalAt(helper, centre.offset(4, 0, 0), new ItemStack(Items.ENCHANTED_BOOK));
        pedestalAt(helper, centre.offset(-4, 0, 0), new ItemStack(ModItems.SALIS_MUNDUS.get()));
        jarAt(helper, centre.offset(0, 0, 5), Aspect.ORDER, 200);
        jarAt(helper, centre.offset(0, 0, -5), Aspect.EXCHANGE, 200);
        click(helper, tile);
        click(helper, tile);
        helper.assertTrue(tile.crafting, "an enchantment can be infused");
        tile.stability = TileInfusionMatrix.STABILITY_CAP;
        for (int i = 0; i < 8000 && tile.crafting; i++) {
            tile.stability = TileInfusionMatrix.STABILITY_CAP;
            run(helper, tile, 1);
        }
        ItemStack made = ((TilePedestal) level.getBlockEntity(centre)).getTheItem();
        helper.assertTrue(made.is(Items.IRON_PICKAXE), "still the pickaxe: " + made);
        helper.assertValueEqual(EnumInfusionEnchantment.getInfusionEnchantmentLevel(made, EnumInfusionEnchantment.REFINING), 1, "refining");

        // what more of it costs, and where it ends
        List<ItemStack> things = List.of(new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(ModItems.SALIS_MUNDUS.get()));
        EnumInfusionEnchantment.addInfusionEnchantment(made, EnumInfusionEnchantment.ESSENCE, 1);
        InfusionRecipe.Input input = new InfusionRecipe.Input(made, things);
        InfusionRecipe recipe = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), input, level).orElseThrow().value();
        helper.assertValueEqual(recipe.getAspects(input).getAmount(Aspect.ORDER), (int) (80 * 2.33F), "the second level, beside another");
        helper.assertValueEqual(EnumInfusionEnchantment.getInfusionEnchantmentLevel(recipe.assemble(input), EnumInfusionEnchantment.REFINING), 2, "raised");
        EnumInfusionEnchantment.addInfusionEnchantment(made, EnumInfusionEnchantment.REFINING, 4);
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), input, level).isEmpty(), "four at most");
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), new InfusionRecipe.Input(new ItemStack(Items.IRON_AXE), things), level).isEmpty(), "only pickaxes refine");
        int warped = 0;
        for (int i = 0; i < 200; i++) {
            warped += PlayerEvents.getFinalWarp(recipe.assemble(new InfusionRecipe.Input(infused(Items.IRON_PICKAXE,
                    EnumInfusionEnchantment.ESSENCE, 1, EnumInfusionEnchantment.ARCING, 1, EnumInfusionEnchantment.COLLECTOR, 1), things)), null);
        }
        helper.assertTrue(warped > 30 && warped < 95, "three in ten warp: " + warped);

        ItemStack crusher = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), new InfusionRecipe.Input(new ItemStack(ModItems.PRIMORDIAL_PEARL.get()), List.of(
                new ItemStack(ModItems.VOID_PICK.get()), new ItemStack(ModItems.VOID_SHOVEL.get()), new ItemStack(ModItems.ELEMENTAL_PICK.get()), new ItemStack(ModItems.ELEMENTAL_SHOVEL.get()))), level)
                .orElseThrow().value().getRecipeOutput();
        helper.assertValueEqual(EnumInfusionEnchantment.getInfusionEnchantments(crusher).size(), 2, "the crusher is made with two");

        Ingredient sharp = new EnchantedIngredient(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 1).toVanilla();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        helper.assertFalse(sharp.test(sword), "a plain sword");
        sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
        helper.assertTrue(sharp.test(sword), "a sharp one");
        clearItems(helper);
        helper.succeed();
    }

    /** A player that can be hurt, unlike a fake one, in this armor from head to legs. */
    private static Player armored(GameTestHelper helper, ItemStack... armor) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS};
        for (int i = 0; i < armor.length; i++) {
            player.setItemSlot(slots[i], armor[i]);
            armor[i].forEachModifier(slots[i], (attribute, modifier) -> player.getAttribute(attribute).addOrUpdateTransientModifier(modifier));
        }
        return player;
    }

    private static double lost(GameTestHelper helper, Player player, DamageSource source, float damage) {
        player.setHealth(20.0F);
        player.invulnerableTime = 0;
        player.hurtServer(helper.getLevel(), source, damage);
        return 20.0 - player.getHealth();
    }

    private static ItemStack[] fortress() {
        return new ItemStack[] {new ItemStack(ModItems.FORTRESS_HELM.get()), new ItemStack(ModItems.FORTRESS_CHEST.get()), new ItemStack(ModItems.FORTRESS_LEGS.get())};
    }

    /** The numbers are worked out by hand from the formulas of Forge 1.12. */
    private static void specialArmor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DamageSources sources = level.damageSources();
        Zombie zombie = spawn(level, EntityType.ZOMBIE, fluidFloor(helper));
        DamageSource blow = sources.mobAttack(zombie);

        ItemStack[] fortress = fortress();
        Player player = armored(helper, fortress);
        assertClose(helper, player.getArmorValue(), 16.0, "armor");
        assertClose(helper, player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 9.0, "toughness");
        assertClose(helper, lost(helper, player, blow, 20.0F), 2.14272, "a blow");
        helper.assertValueEqual(List.of(fortress[0].getDamageValue(), fortress[1].getDamageValue(), fortress[2].getDamageValue()), List.of(3, 6, 5), "wear");
        assertClose(helper, lost(helper, player, sources.inFire(), 20.0F), 1.088, "fire");
        assertClose(helper, lost(helper, player, sources.thorns(zombie), 20.0F), 3.548735, "thorns");
        assertClose(helper, lost(helper, player, sources.magic(), 10.0F), 10.0, "magic goes past it");
        int before = fortress[0].getDamageValue();
        assertClose(helper, lost(helper, player, sources.anvil(zombie), 20.0F), 1.52928, "an anvil");
        helper.assertValueEqual(fortress[0].getDamageValue() - before, 7, "the helmet takes most of it");
        helper.assertValueEqual(SpecialArmorEvents.getArmorDisplay(player), 3, "bar");

        ItemStack[] robes = {new ItemStack(ModItems.VOID_ROBE_HELM.get()), new ItemStack(ModItems.VOID_ROBE_CHEST.get()), new ItemStack(ModItems.VOID_ROBE_LEGS.get())};
        Player robed = armored(helper, robes);
        assertClose(helper, lost(helper, robed, blow, 20.0F), 0.982857, "a blow to the robes");
        helper.assertValueEqual(SpecialArmorEvents.getArmorDisplay(robed), 0, "robes count once on the bar");
        assertClose(helper, CasterManager.getTotalVisDiscount(robed), 0.15, "vis discount");
        helper.assertValueEqual(WarpEvents.getWarpFromGear(robed), 9, "warp");
        helper.assertTrue(EntityUtils.hasGoggles(robed) && !EntityUtils.hasGoggles(player), "goggles in the hood");
        robes[1].setDamageValue(10);
        robed.tickCount = 20;
        robes[1].inventoryTick(level, robed, EquipmentSlot.CHEST);
        helper.assertValueEqual(robes[1].getDamageValue(), 8, "mends itself");

        // plain armor is as it was
        Player plain = armored(helper, new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_LEGGINGS));
        assertClose(helper, lost(helper, plain, blow, 10.0F), CombatRules.getDamageAfterAbsorb(plain, 10.0F, blow, 17.0F, 6.0F), "diamond");
        zombie.discard();
        clearItems(helper);
        helper.succeed();
    }

    private static void fortressMasks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ItemStack helmet = new ItemStack(ModItems.FORTRESS_HELM.get());
        helmet.setDamageValue(7);
        List<ItemStack> goggles = List.of(new ItemStack(Items.SLIME_BALL), new ItemStack(ModItems.GOGGLES.get()));
        List<ItemStack> ghost = List.of(new ItemStack(Items.BONE_MEAL), new ItemStack(ModItems.PLATE_IRON.get()), new ItemStack(ModItems.PLATE_IRON.get()),
                new ItemStack(Items.LEATHER), new ItemStack(Items.POISONOUS_POTATO), new ItemStack(Items.WITHER_SKELETON_SKULL));
        for (List<ItemStack> things : List.of(goggles, ghost)) {
            InfusionRecipe.Input input = new InfusionRecipe.Input(helmet, things);
            helmet = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), input, level).orElseThrow().value().assemble(input);
        }
        helper.assertTrue(helmet.getDamageValue() == 7 && helmet.has(ModDataComponents.GOGGLES.get()), "the same helmet, with goggles");
        Player player = armored(helper, helmet);
        helper.assertTrue(EntityUtils.hasGoggles(player) && ItemFortressArmor.wearsMask(player, ItemFortressArmor.ANGRY_GHOST), "and with a mask");
        helper.assertValueEqual(SpecialArmorEvents.getArmorDisplay(player), 2, "the mask protects as well");

        Zombie zombie = spawn(level, EntityType.ZOMBIE, centre);
        lost(helper, player, level.damageSources().mobAttack(zombie), 15.0F);
        helper.assertValueEqual(zombie.getEffect(MobEffects.WITHER).getDuration(), 80, "withers who hits");

        helmet.set(ModDataComponents.MASK.get(), ItemFortressArmor.SIPPING_FIEND);
        player.setHealth(10.0F);
        zombie.hurtServer(level, level.damageSources().playerAttack(player), 13.0F);
        assertClose(helper, player.getHealth(), 11.0, "sips from who is hit");
        zombie.discard();

        // no worn robes for the void ones
        List<ItemStack> things = List.of(new ItemStack(ModItems.CLOTH_LEGS.get()), new ItemStack(ModItems.PLATE_VOID.get()), new ItemStack(ModItems.PLATE_VOID.get()),
                new ItemStack(ModItems.SALIS_MUNDUS.get()), new ItemStack(ModItems.FABRIC.get()), new ItemStack(Items.LEATHER));
        InfusionRecipe.Input input = new InfusionRecipe.Input(new ItemStack(ModItems.VOID_LEGS.get()), things);
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), input, level).orElseThrow().value().assemble(input).is(ModItems.VOID_ROBE_LEGS), "void robes");
        things.getFirst().setDamageValue(1);
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), input, level).isEmpty(), "not of worn ones");
        clearItems(helper);
        helper.succeed();
    }

    private static void baubleSlots(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BaublesContainer baubles = BaublesApi.getBaubles(player);
        ContainerPlayerExpanded menu = new ContainerPlayerExpanded(1, player.getInventory());
        int main = ContainerPlayerExpanded.BAUBLES_START + BaublesContainer.SLOTS;
        List<Item> things = List.of(ModItems.GOGGLES.get(), ModItems.GOGGLES.get(), ModItems.RING_MUNDANE.get(), ModItems.RING_FANCY.get(),
                ModItems.CLOUD_RING.get(), ModItems.AMULET_VIS_FOUND.get(), ModItems.GIRDLE_FANCY.get(), ModItems.CHARM_UNDYING.get());
        for (int i = 0; i < things.size(); i++) {
            player.getInventory().setItem(9 + i, new ItemStack(things.get(i)));
            menu.quickMoveStack(player, main + i);
        }
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GOGGLES), "goggles go on the head first");
        List<Item> worn = baubles.getItems().stream().map(ItemStack::getItem).toList();
        helper.assertValueEqual(worn, List.of(ModItems.AMULET_VIS_FOUND.get(), ModItems.RING_MUNDANE.get(), ModItems.RING_FANCY.get(), ModItems.GIRDLE_FANCY.get(),
                ModItems.GOGGLES.get(), Items.AIR, ModItems.CHARM_UNDYING.get()), "slots");
        helper.assertTrue(player.getInventory().getItem(13).is(ModItems.CLOUD_RING), "no third ring");
        menu.quickMoveStack(player, ContainerPlayerExpanded.BAUBLES_START + 1);
        helper.assertTrue(baubles.getItem(1).isEmpty() && player.getInventory().getItem(9).is(ModItems.RING_MUNDANE), "taken off again");
        ItemStack ring = new ItemStack(ModItems.RING_MUNDANE.get());
        for (int slot = 0; slot < BaublesContainer.SLOTS; slot++) {
            helper.assertValueEqual(menu.getSlot(ContainerPlayerExpanded.BAUBLES_START + slot).mayPlace(ring), slot == 1 || slot == 2, "ring in slot " + slot);
            helper.assertFalse(menu.getSlot(ContainerPlayerExpanded.BAUBLES_START + slot).mayPlace(new ItemStack(Items.STICK)), "stick in slot " + slot);
        }

        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        BaublesContainer read = BaublesContainer.CODEC.codec().parse(ops, BaublesContainer.CODEC.codec().encodeStart(ops, baubles).getOrThrow()).getOrThrow();
        for (int slot = 0; slot < BaublesContainer.SLOTS; slot++) {
            helper.assertTrue(ItemStack.matches(read.getItem(slot), baubles.getItem(slot)), "saved slot " + slot);
        }

        menu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        assertStack(helper, menu.getSlot(0).getItem(), Items.OAK_PLANKS, 4, "the grid crafts");

        List<ItemEntity> drops = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(player, helper.getLevel().damageSources().generic(), drops, false));
        helper.assertValueEqual(drops.size(), 5, "drops of the dead");
        helper.assertTrue(baubles.isEmpty(), "nothing stays");
        helper.succeed();
    }

    private static void baublePowers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        setVis(helper, 50.0F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(TABLE)));
        BaublesContainer baubles = BaublesApi.getBaubles(player);
        baubles.setItem(1, new ItemStack(ModItems.RING_APPRENTICE.get()));
        baubles.setItem(4, new ItemStack(ModItems.GOGGLES.get()));
        assertClose(helper, CasterManager.getTotalVisDiscount(player), 0.10, "discount of ring and goggles");
        helper.assertTrue(EntityUtils.hasGoggles(player), "goggles as a bauble");
        player.setData(ModAttachments.WARP, ThaumcraftCapabilities.getWarp(player).add(WarpType.PERMANENT, 60));
        baubles.setItem(6, new ItemStack(ModItems.VOIDSEER_CHARM.get()));
        assertClose(helper, CasterManager.getTotalVisDiscount(player), 0.25, "discount of the pearl");
        helper.assertValueEqual(WarpEvents.getWarpFromGear(player), 3, "warp of the pearl");

        assertClose(helper, lost(helper, player, level.damageSources().fall(), 15.0F), 15.0, "a fall");
        baubles.setItem(2, new ItemStack(ModItems.CLOUD_RING.get()));
        assertClose(helper, lost(helper, player, level.damageSources().fall(), 15.0F), 3.0, "a fall with the ring");

        // the amulet fills the hotbar, then the baubles
        ItemStack boots = new ItemStack(ModItems.TRAVELLER_BOOTS.get());
        ItemStack charm = new ItemStack(ModItems.VERDANT_CHARM.get());
        player.getInventory().setItem(3, boots);
        baubles.setItem(6, charm);
        ItemStack amulet = new ItemStack(ModItems.AMULET_VIS_CRAFTED.get());
        for (player.tickCount = 1; player.tickCount <= 20; player.tickCount++) {
            ModItems.AMULET_VIS_CRAFTED.get().onWornTick(amulet, player);
        }
        helper.assertValueEqual(RechargeHelper.getCharge(boots), 4, "vis in the boots");
        player.getInventory().setItem(3, ItemStack.EMPTY);
        player.tickCount = 40;
        ModItems.AMULET_VIS_FOUND.get().onWornTick(amulet, player);
        helper.assertValueEqual(RechargeHelper.getCharge(charm), 1, "vis in the charm");

        charm.set(ModDataComponents.CHARGE.get(), 40);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        helper.assertTrue(!player.hasEffect(MobEffects.WITHER) && player.hasEffect(MobEffects.POISON), "one cure at a time");
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        helper.assertTrue(!player.hasEffect(MobEffects.POISON) && RechargeHelper.getCharge(charm) == 10, "cures cost 20 and 10");
        player.setHealth(10.0F);
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        assertClose(helper, player.getHealth(), 10.0, "the plain charm does not heal");
        charm.set(ModDataComponents.CHARM_TYPE.get(), ItemVerdantCharm.LIFE);
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        assertClose(helper, player.getHealth(), 11.0, "lifegiver");
        charm.set(ModDataComponents.CHARM_TYPE.get(), ItemVerdantCharm.SUSTAIN);
        player.setAirSupply(50);
        player.getFoodData().setFoodLevel(10);
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        ModItems.VERDANT_CHARM.get().onWornTick(charm, player);
        helper.assertValueEqual(List.of(player.getAirSupply(), player.getFoodData().getFoodLevel(), RechargeHelper.getCharge(charm)), List.of(300, 11, 3), "sustainer");

        baubles.setItem(6, new ItemStack(ModItems.CHARM_UNDYING.get()));
        player.setHealth(5.0F);
        player.invulnerableTime = 0;
        player.hurtServer(level, level.damageSources().magic(), 100.0F);
        helper.assertTrue(player.getHealth() == 1.0F && player.hasEffect(MobEffects.REGENERATION) && baubles.getItem(6).isEmpty(), "undying once");

        ServerPlayer reader = player(helper);
        BaublesApi.getBaubles(reader).setItem(4, new ItemStack(ModItems.CURIOSITY_BAND.get()));
        ExperienceOrb orb = new ExperienceOrb(level, 0.0, 0.0, 0.0, 101);
        int known = theories(reader);
        NeoForge.EVENT_BUS.post(new PlayerXpEvent.PickupXp(reader, orb));
        helper.assertTrue(orb.getValue() == 51 && theories(reader) == known + 1, "half of the orb becomes a theory");
        helper.succeed();
    }

    private static int theories(Player player) {
        return ResearchCategories.CATEGORIES.keySet().stream().mapToInt(c -> ThaumcraftCapabilities.getKnowledge(player).getKnowledgeRaw(KnowledgeType.THEORY, c)).sum();
    }

    private static void runicShield(GameTestHelper helper) {
        setVis(helper, 50.0F);
        BlockPos pos = helper.absolutePos(TABLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(pos));
        ItemStack chest = new ItemStack(ModItems.CLOTH_CHEST.get());
        chest.set(ModDataComponents.RUNIC.get(), 2);
        ItemStack ring = new ItemStack(ModItems.RING_MUNDANE.get());
        ring.set(ModDataComponents.RUNIC.get(), 1);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        BaublesApi.getBaubles(player).setItem(1, ring);
        player.tickCount = 20;
        float before = AuraHelper.getVis(helper.getLevel(), pos);
        double[][] steps = {{10000, 1}, {11999, 1}, {12001, 2}, {14002, 3}, {20000, 3}}; // 2 s for each
        for (double[] step : steps) {
            PlayerEvents.tickRunicShield(player, (long) step[0]);
            assertClose(helper, player.getAbsorptionAmount(), step[1], "shield at " + step[0]);
        }
        assertClose(helper, before - AuraHelper.getVis(helper.getLevel(), pos), 3.0, "vis for the shield");
        BaublesApi.getBaubles(player).setItem(1, ItemStack.EMPTY);
        PlayerEvents.tickRunicShield(player, 20001);
        assertClose(helper, player.getAbsorptionAmount(), 2.0, "without the ring");
        assertClose(helper, lost(helper, player, helper.getLevel().damageSources().magic(), 5.0F), 3.0, "a blow through the shield");
        steps = new double[][] {{30000, 0}, {33999, 0}, {34001, 1}}; // a broken one waits 4 s
        for (double[] step : steps) {
            PlayerEvents.tickRunicShield(player, (long) step[0]);
            assertClose(helper, player.getAbsorptionAmount(), step[1], "broken shield at " + step[0]);
        }

        ServerLevel level = helper.getLevel();
        ItemStack salis = new ItemStack(ModItems.SALIS_MUNDUS.get());
        ItemStack amber = new ItemStack(ModItems.AMBER.get());
        InfusionRecipe.Input first = new InfusionRecipe.Input(new ItemStack(Items.DIAMOND_BOOTS), List.of(amber, salis));
        InfusionRecipe recipe = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), first, level).orElseThrow().value();
        helper.assertValueEqual(List.of(recipe.getInstability(first), recipe.getAspects(first).getAmount(Aspect.PROTECT), recipe.getAspects(first).getAmount(Aspect.ENERGY)), List.of(5, 40, 20), "first shield");
        ItemStack boots = recipe.assemble(first);
        helper.assertValueEqual(PlayerEvents.getRunicCharge(boots), 1, "shield of the boots");
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), new InfusionRecipe.Input(boots, List.of(amber, salis)), level).isEmpty(), "the second needs more amber");
        boots.set(ModDataComponents.RUNIC.get(), 2);
        InfusionRecipe.Input third = new InfusionRecipe.Input(boots, List.of(amber, salis, amber, amber));
        recipe = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), third, level).orElseThrow().value();
        helper.assertValueEqual(List.of(recipe.getInstability(third), recipe.getAspects(third).getAmount(Aspect.PROTECT), PlayerEvents.getRunicCharge(recipe.assemble(third))), List.of(6, 100, 3), "third shield");
        helper.assertTrue(level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), new InfusionRecipe.Input(new ItemStack(Items.STICK), List.of(amber, salis)), level).isEmpty(), "not on sticks");
        helper.succeed();
    }

    /** A focus of these elements; the settings are given as name, value. */
    private static FocusNode node(FocusNode node, Object... settings) {
        node.initialize();
        for (int i = 0; i < settings.length; i += 2) {
            node.getSetting((String) settings[i]).setValue((Integer) settings[i + 1]);
        }
        return node;
    }

    private static FocusPackage focusPack(FocusNode... nodes) {
        FocusPackage pack = new FocusPackage();
        pack.addNode(new FocusMediumRoot());
        int complexity = 0;
        for (FocusNode node : nodes) {
            pack.addNode(node);
            complexity += node.getComplexity();
        }
        pack.setComplexity(complexity);
        return pack;
    }

    private static ItemStack focus(FocusNode... nodes) {
        ItemStack focus = new ItemStack(ModItems.FOCUS_1.get());
        ItemFocus.setPackage(focus, focusPack(nodes));
        return focus;
    }

    /** A new player each time, as they all have to wait after a cast. */
    private static InteractionResult cast(GameTestHelper helper, BlockPos from, float pitch, FocusNode... nodes) {
        ItemStack gauntlet = new ItemStack(ModItems.CASTER_BASIC.get());
        ModItems.CASTER_BASIC.get().setFocus(gauntlet, focus(nodes));
        ServerPlayer player = digger(helper, from, gauntlet);
        player.setYRot(-90.0F);
        player.setXRot(pitch);
        return gauntlet.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }

    /** For what looks for its caster in the world, where the players of the tests are not. */
    private static EntityPech castByPech(GameTestHelper helper, BlockPos from, FocusNode... nodes) {
        EntityPech pech = target(helper.getLevel(), ModEntities.PECH.get(), from);
        pech.setInvulnerable(true);
        FocusEngine.castFocusPackage(pech, focusPack(nodes));
        return pech;
    }

    private static <T extends Mob> T target(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T mob = spawn(level, type, pos);
        mob.setNoAi(true);
        return mob;
    }

    private static void focusCasting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos table = helper.absolutePos(TABLE);
        FocusNode fire = node(new FocusEffectFire(), "power", 3, "duration", 2);
        ItemStack focus = focus(new FocusMediumTouch(), fire);
        assertClose(helper, ItemFocus.getVisCost(focus), 2.0, "vis for a complexity of 10");
        helper.assertValueEqual(ItemFocus.getActivationTime(focus), 5, "ticks between casts");
        helper.assertValueEqual(ItemFocus.getFocusColor(focus), 16734721, "colour of fire");
        helper.assertValueEqual(ItemFocus.getPackage(focus).serialize(), ItemFocus.getPackage(focus).serialize(), "saved focus");
        helper.assertValueEqual(ItemFocus.getSortingHelper(focus), ItemFocus.getSortingHelper(focus(new FocusMediumTouch(), fire)), "same foci");
        helper.assertFalse(ItemFocus.getSortingHelper(focus).equals(ItemFocus.getSortingHelper(focus(new FocusMediumTouch(), node(new FocusEffectFire())))),
                "weaker fire is another focus");

        setVis(helper, 50.0F);
        Pig pig = target(level, EntityType.PIG, centre.east(2));
        ItemStack gauntlet = new ItemStack(ModItems.CASTER_BASIC.get());
        ModItems.CASTER_BASIC.get().setFocus(gauntlet, focus);
        ServerPlayer player = digger(helper, centre, gauntlet);
        player.setYRot(-90.0F);
        player.setXRot(20.0F);
        helper.assertTrue(gauntlet.use(level, player, InteractionHand.MAIN_HAND).consumesAction(), "casts");
        assertClose(helper, pig.getHealth(), 4.0, "burnt pig");
        helper.assertValueEqual(pig.getRemainingFireTicks(), 100, "on fire");
        assertClose(helper, AuraHelper.getVis(level, table), 48.0, "vis after the cast");
        helper.assertTrue(gauntlet.use(level, player, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "has to wait");
        assertClose(helper, AuraHelper.getVis(level, table), 48.0, "vis while waiting");
        pig.discard();

        // a touch goes as far as a hand, a bolt 16 blocks
        pig = target(level, EntityType.PIG, centre.east(6));
        cast(helper, centre, 9.0F, new FocusMediumTouch(), node(new FocusEffectFlux()));
        assertClose(helper, pig.getHealth(), 10.0, "too far to touch");
        cast(helper, centre, 9.0F, new FocusMediumBolt(), node(new FocusEffectFlux()));
        assertClose(helper, pig.getHealth(), 6.0, "in reach of a bolt");
        pig.discard();

        // both halves of a split hurt, with three quarters of the power
        pig = target(level, EntityType.PIG, centre.east(2));
        FocusModSplitTarget split = new FocusModSplitTarget();
        for (FocusNode effect : new FocusNode[] {node(new FocusEffectFlux()), node(new FocusEffectFrost())}) {
            FocusPackage part = new FocusPackage();
            part.addNode(effect);
            split.getSplitPackages().add(part);
        }
        cast(helper, centre, 20.0F, new FocusMediumTouch(), split);
        assertClose(helper, pig.getHealth(), 4.0, "hurt by both");
        helper.assertTrue(pig.hasEffect(MobEffects.SLOWNESS), "and slowed");
        pig.discard();

        FocusModScatter scatter = (FocusModScatter) node(new FocusModScatter(), "forks", 4, "cone", 90);
        FocusPackage pack = focusPack(scatter);
        pack.initialize(player);
        scatter.setPackage(pack);
        scatter.setParent((FocusNode) pack.nodes.getFirst());
        helper.assertValueEqual(scatter.supplyTrajectories().length, 4, "forks");
        helper.assertValueEqual(scatter.getComplexity(), 4, "complexity of the scatter");
        assertClose(helper, scatter.getPowerMultiplier(), 0.5, "power of each fork");

        setVis(helper, 1.0F);
        helper.assertTrue(cast(helper, centre, 20.0F, new FocusMediumTouch(), fire) == InteractionResult.FAIL, "too little vis");
        helper.succeed();
    }

    private static void focusEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos at = centre.east(2);
        setVis(helper, 200.0F);
        FocusMediumTouch touch = new FocusMediumTouch();

        Pig pig = target(level, EntityType.PIG, at);
        cast(helper, centre, 20.0F, touch, node(new FocusEffectAir(), "power", 2));
        assertClose(helper, pig.getHealth(), 7.0, "blown pig");
        helper.assertTrue(pig.getDeltaMovement().x > 0.3, "pushed away, got " + pig.getDeltaMovement());
        pig.setHealth(4.0F);
        cast(helper, centre, 20.0F, touch, node(new FocusEffectHeal(), "power", 3));
        assertClose(helper, pig.getHealth(), 7.0, "healed pig");
        pig.invulnerableTime = 0;
        cast(helper, centre, 20.0F, touch, node(new FocusEffectCurse(), "power", 2, "duration", 3));
        assertClose(helper, pig.getHealth(), 4.0, "cursed pig");
        MobEffectInstance poison = pig.getEffect(MobEffects.POISON);
        helper.assertTrue(poison != null && poison.getDuration() == 60 && poison.getAmplifier() == 1, "poisoned, got " + poison);
        pig.discard();

        Zombie zombie = target(level, EntityType.ZOMBIE, at);
        cast(helper, centre, 20.0F, touch, node(new FocusEffectHeal(), "power", 3));
        assertClose(helper, zombie.getHealth(), 15.5, "healed zombie");
        zombie.discard();
        EnderMan enderMan = target(level, EntityType.ENDERMAN, at);
        cast(helper, centre, 0.0F, touch, node(new FocusEffectFlux(), "power", 5));
        assertClose(helper, enderMan.getHealth(), 40.0, "endermen dodge");
        enderMan.discard();

        // onto the floor
        cast(helper, centre, 40.0F, touch, node(new FocusEffectCurse(), "power", 1));
        helper.assertTrue(level.getBlockState(at).is(ModBlocks.EFFECT_SAP.get()), "sap on the floor");
        helper.assertTrue(level.getBlockState(centre.west(3)).isAir(), "but not everywhere");
        pig = target(level, EntityType.PIG, at);
        level.getBlockState(at).entityInside(level, at, pig, InsideBlockEffectApplier.NOOP, true);
        helper.assertTrue(pig.hasEffect(MobEffects.WITHER) && pig.hasEffect(MobEffects.SLOWNESS) && pig.hasEffect(MobEffects.HUNGER), "sapped pig");
        level.setBlockAndUpdate(at, ModBlocks.EFFECT_SHOCK.get().defaultBlockState());
        level.getBlockState(at).entityInside(level, at, pig, InsideBlockEffectApplier.NOOP, true);
        assertClose(helper, pig.getHealth(), 9.0, "shocked pig");
        pig.discard();
        fluidFloor(helper);
        level.setBlockAndUpdate(at.below(), Blocks.WATER.defaultBlockState());
        cast(helper, centre, 45.0F, touch, node(new FocusEffectFrost(), "power", 2));
        helper.assertTrue(level.getBlockState(at.below()).is(Blocks.FROSTED_ICE), "frozen water");
        fluidFloor(helper);
        cast(helper, centre, 40.0F, touch, node(new FocusEffectFire(), "duration", 1));
        helper.assertTrue(level.getBlockState(at).is(Blocks.FIRE), "fire on the floor");
        fluidFloor(helper);
        helper.succeed();
    }

    /** Stone: the root of 150 is 12.2, at 5 a tick that takes three. */
    private static void focusBreaking(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        setVis(helper, 100.0F);
        BlockPos leaves = centre.east(2);
        BlockPos stone = leaves.above();
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(leaves, Blocks.OAK_LEAVES.defaultBlockState());
        cast(helper, centre, 0.0F, new FocusMediumTouch(), node(new FocusEffectBreak(), "power", 5, "silk", 1));
        cast(helper, centre, 35.0F, new FocusMediumTouch(), node(new FocusEffectEarth(), "power", 5));
        // 2 for the touch, 15 + 4 for the breaking, 15 for the earth
        assertClose(helper, AuraHelper.getVis(level, centre), 100.0 - 21 / 5.0 - 17 / 5.0, "vis for both");
        AuraHelper.drainVis(level, stone, Float.MAX_VALUE, false);
        AuraHelper.addVis(level, stone, 50.0F);
        for (int tick = 1; tick <= 3; tick++) {
            helper.assertFalse(level.getBlockState(stone).isAir(), "stone before tick " + tick);
            BlockBreaker.tick(level);
        }
        helper.assertTrue(level.getBlockState(stone).isAir(), "broken stone");
        helper.assertTrue(level.getBlockState(leaves).isAir(), "broken leaves");
        helper.assertValueEqual(dropped(level, stone, Items.STONE), 1, "stone by silk touch");
        assertClose(helper, AuraHelper.getVis(level, stone), 50.0 - 0.5 - 0.1, "vis for the blocks");

        level.setBlockAndUpdate(stone, Blocks.DIAMOND_ORE.defaultBlockState());
        cast(helper, centre, 0.0F, new FocusMediumTouch(), node(new FocusEffectBreak(), "power", 5));
        for (int tick = 0; tick < 4; tick++) {
            BlockBreaker.tick(level);
        }
        helper.assertValueEqual(dropped(level, stone, Items.DIAMOND), 1, "a diamond without a pickaxe");
        clearItems(helper);
        fluidFloor(helper);
        helper.succeed();
    }

    private static void focusProjectiles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityPech pech = target(level, ModEntities.PECH.get(), centre.west(3));
        // off a wall
        for (int y = 0; y < 2; y++) {
            level.setBlockAndUpdate(centre.above(y), Blocks.STONE.defaultBlockState());
        }
        FocusPackage pack = focusPack(node(new FocusEffectFlux()));
        pack.initialize(pech);
        pack.setCasterUUID(pech.getUUID());
        Trajectory east = new Trajectory(pech.position().add(0.0, 1.0, 0.0), new Vec3(1.0, 0.0, 0.0));
        EntityFocusProjectile ball = new EntityFocusProjectile(pack, 1.0F, east, EntityFocusProjectile.BOUNCY);
        level.addFreshEntity(ball);
        for (int i = 0; i < 4; i++) {
            ball.tick();
        }
        helper.assertTrue(ball.isAlive() && ball.getDeltaMovement().x < -0.7, "bounced, got " + ball.getDeltaMovement());
        ball.discard();
        fluidFloor(helper);

        // after a zombie on the side
        Zombie zombie = target(level, EntityType.ZOMBIE, centre.east(3).north(2));
        ball = new EntityFocusProjectile(pack, 0.5F, east, EntityFocusProjectile.SEEKING_HOSTILE);
        level.addFreshEntity(ball);
        for (int i = 0; i < 6; i++) {
            ball.tickCount++;
            ball.tick();
        }
        helper.assertTrue(ball.getDeltaMovement().z < -0.1, "turned to the zombie, got " + ball.getDeltaMovement());
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        ball.saveWithoutId(saved);
        EntityFocusProjectile loaded = new EntityFocusProjectile(ModEntities.FOCUS_PROJECTILE.get(), level);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertValueEqual(loaded.getSpecial(), EntityFocusProjectile.SEEKING_HOSTILE, "still seeking after loading");
        ball.discard();
        zombie.discard();

        // and as the mages throw it
        pech.setPechType(EntityPech.MAGE);
        Cow cow = target(level, EntityType.COW, centre.east());
        pech.performRangedAttack(cow, 1.0F);
        helper.assertValueEqual(level.getEntitiesOfClass(EntityFocusProjectile.class, new AABB(centre).inflate(6.0)).size(), 1, "one ball");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(cow.getHealth() < 10.0F, "the ball hit");
            helper.assertTrue(level.getEntitiesOfClass(EntityFocusProjectile.class, new AABB(centre).inflate(6.0)).isEmpty(), "and is gone");
            cow.discard();
            pech.discard();
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void focusPouch(GameTestHelper helper) {
        ItemCaster caster = ModItems.CASTER_BASIC.get();
        ItemStack gauntlet = new ItemStack(caster);
        ServerPlayer player = digger(helper, helper.absolutePos(TABLE), new ItemStack(ModItems.FOCUS_POUCH.get()));
        List<ItemStack> foci = new ArrayList<>(List.of(focus(new FocusMediumTouch(), node(new FocusEffectFire())),
                focus(new FocusMediumTouch(), node(new FocusEffectAir())), focus(new FocusMediumBolt(), node(new FocusEffectFlux()))));
        foci.sort(Comparator.comparing(ItemFocus::getSortingHelper));

        // two go into the pouch, the pouch does not
        for (int i = 0; i < 2; i++) {
            player.getInventory().setItem(9 + i, foci.get(i).copy());
        }
        ContainerFocusPouch menu = new ContainerFocusPouch(1, player.getInventory());
        for (int i = 0; i < 2; i++) {
            menu.quickMoveStack(player, ItemFocusPouch.SLOTS + i);
        }
        int held = ItemFocusPouch.SLOTS + 27 + player.getInventory().getSelectedSlot();
        helper.assertTrue(menu.quickMoveStack(player, held).isEmpty(), "the pouch stays");
        menu.clicked(held, 0, ContainerInput.PICKUP, player);
        ItemStack pouch = player.getMainHandItem();
        helper.assertTrue(menu.getCarried().isEmpty() && pouch.is(ModItems.FOCUS_POUCH.get()), "in the hand");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.STICK)), "no sticks");
        helper.assertTrue(ItemStack.matches(ItemFocusPouch.getInventory(pouch).get(1), foci.get(1)), "saved in the pouch");

        // on the belt it gives out its foci and takes them back
        BaublesContainer baubles = BaublesApi.getBaubles(player);
        baubles.setItem(3, pouch.copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, gauntlet);
        player.getInventory().setItem(20, foci.get(2).copy());
        helper.assertValueEqual(List.copyOf(CasterManager.getFoci(player).keySet()), foci.stream().map(ItemFocus::getSortingHelper).toList(), "all foci");
        for (int i : new int[] {0, 2, 1}) {
            CasterManager.changeFocus(gauntlet, player, ItemFocus.getSortingHelper(foci.get(i)));
            helper.assertTrue(ItemStack.matches(caster.getFocusStack(gauntlet), foci.get(i)), "focus " + i);
            helper.assertValueEqual(CasterManager.getFoci(player).size(), 2, "the others");
        }
        CasterManager.changeFocus(gauntlet, player, CasterManager.REMOVE);
        helper.assertTrue(caster.getFocus(gauntlet) == null, "taken out");
        helper.assertValueEqual(ItemFocusPouch.getInventory(baubles.getItem(3)).stream().filter(stack -> !stack.isEmpty()).count(), 3L, "all in the pouch");
        helper.succeed();
    }

    private static void focusTree(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        FocusTree tree = new FocusTree();
        int place = tree.reset();
        helper.assertTrue(tree.parts(place, novice(helper)).isEmpty(), "a novice knows no elements");
        List<String> parts = tree.parts(place, player);
        helper.assertTrue(parts.contains("thaumcraft.TOUCH") && parts.contains("thaumcraft.FIRE") && parts.contains("thaumcraft.SPLITTARGET")
                && !parts.contains("ROOT"), "elements after the caster: " + parts);

        place = tree.set(tree.set(place, "thaumcraft.TOUCH"), "thaumcraft.SPLITTARGET");
        int left = place;
        int split = tree.nodes.get(left).parent;
        int right = tree.nodes.get(split).children[1];
        helper.assertTrue(!tree.parts(left, player).contains("thaumcraft.TOUCH"), "touch needs a trajectory, the split gives targets");
        tree.set(left, "thaumcraft.FIRE");
        helper.assertTrue(tree.cost().unfinished() && !tree.isAllowed(player) && tree.generateFocus() == null, "one place is still empty");
        tree.set(right, "thaumcraft.FIRE");
        tree.layout();
        split = tree.nodes.values().stream().filter(n -> n.node instanceof FocusModSplit).findFirst().orElseThrow().id;
        int[] ends = tree.nodes.get(split).children;
        helper.assertTrue(tree.nodes.get(ends[0]).x < tree.nodes.get(ends[1]).x, "the branches lie apart");

        int fire = node(new FocusEffectFire()).getComplexity();
        int wanted = node(new FocusMediumTouch()).getComplexity() + node(new FocusModSplitTarget()).getComplexity() + fire + (int) (fire * 1.5F);
        helper.assertValueEqual(tree.cost().complexity(), wanted, "complexity, the second fire costs half as much more");
        helper.assertValueEqual(tree.cost().crystals().getAmount(Aspect.FIRE), 2, "fire crystals");
        helper.assertTrue(tree.isAllowed(player) && !tree.isAllowed(novice(helper)), "only who knows the elements may use them");
        FocusPackage made = tree.generateFocus();
        helper.assertValueEqual(made.nodes.size(), 3, "elements up to the split");
        helper.assertValueEqual(((FocusModSplit) made.nodes.get(2)).getSplitPackages().size(), 2, "branches");

        FocusTree copy = new FocusTree();
        copy.deserialize(tree.serialize());
        helper.assertValueEqual(copy.cost().complexity(), wanted, "complexity after a trip over the network");
        List<CompoundTag> broken = new ArrayList<>(tree.serialize());
        broken.removeLast();
        copy.deserialize(broken);
        helper.assertTrue(copy.isEmpty(), "a plan with a hole is thrown away");

        // the same again where it is empties what comes after it
        tree.set(split, "thaumcraft.SPLITTARGET");
        helper.assertTrue(tree.cost().unfinished(), "the branches are empty again");
        helper.succeed();
    }

    private static void focalManipulator(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.WAND_WORKBENCH.get());
        helper.setBlock(TABLE.above(), ModBlocks.ARCANE_WORKBENCH_CHARGER.get());
        helper.assertBlockPresent(ModBlocks.ARCANE_WORKBENCH_CHARGER.get(), TABLE.above());
        helper.setBlock(TABLE.above(), Blocks.AIR);
        TileFocalManipulator tile = helper.getBlockEntity(TABLE, TileFocalManipulator.class);
        ServerPlayer player = player(helper);
        ContainerFocalManipulator menu = new ContainerFocalManipulator(1, player.getInventory(), tile);
        player.containerMenu = menu;
        player.getInventory().setItem(0, new ItemStack(ModItems.FOCUS_1.get()));
        menu.quickMoveStack(player, 28);
        helper.assertTrue(tile.getTheItem().is(ModItems.FOCUS_1.get()), "the focus went into its slot: " + tile.getTheItem());

        FocusTree plan = new FocusTree();
        plan.set(plan.set(plan.reset(), "thaumcraft.TOUCH"), "thaumcraft.FIRE");
        tile.tree.deserialize(plan.serialize());
        tile.focusName = "Match";
        player.setExperienceLevels(30);
        menu.clickMenuButton(player, 0);
        helper.assertTrue(tile.vis == 0.0F && player.experienceLevel == 30, "no crystals, no focus and nothing lost");

        player.getInventory().setItem(5, ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FIRE).copyWithCount(3));
        player.getInventory().setItem(6, ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.AVERSION).copyWithCount(3));
        player.setExperienceLevels(0);
        menu.clickMenuButton(player, 0);
        helper.assertTrue(tile.vis == 0.0F && player.getInventory().getItem(5).getCount() == 3, "no levels, no focus and nothing lost");

        player.setExperienceLevels(30);
        menu.clickMenuButton(player, 0);
        FocusTree.Cost cost = plan.cost();
        int maxComplexity = ModItems.FOCUS_1.get().getMaxComplexity();
        assertClose(helper, tile.vis, cost.complexity() * 10 + maxComplexity / 5, "vis to draw");
        helper.assertValueEqual(player.experienceLevel, 30 - cost.levels(), "levels left");
        helper.assertValueEqual(player.getInventory().getItem(5).getCount(), 2, "crystals left");
        for (int i = 0; i < 400 && tile.vis > 0.0F; i++) {
            setVis(helper, 100);
            TileFocalManipulator.serverTick(helper.getLevel(), tile.getBlockPos(), tile.getBlockState(), tile);
        }
        ItemStack made = tile.getTheItem();
        helper.assertTrue(ItemFocus.getPackage(made) != null && ItemFocus.getPackage(made).nodes.size() == 3, "the plan is in the focus");
        helper.assertValueEqual(made.getHoverName().getString(), "Match", "name");
        helper.assertTrue(tile.tree.isEmpty() && tile.crystals.size() == 0, "ready for the next one");

        // taking the focus out while it is being made
        tile.tree.deserialize(plan.serialize());
        menu.clickMenuButton(player, 0);
        helper.assertTrue(tile.vis > 0.0F, "a made focus can be made again");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(tile.vis == 0.0F && tile.tree.isEmpty(), "nothing goes on without a focus");
        helper.succeed();
    }

    private static void focusPlan(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos floor = fluidFloor(helper).below();
        clearItems(helper);
        setVis(helper, 100.0F);
        // the area may reach into other chunks, which an earlier test may have drained
        for (BlockPos corner : List.of(floor.offset(-2, 0, -1), floor.offset(2, 0, -1), floor.offset(-2, 0, 1), floor.offset(2, 0, 1))) {
            AuraHelper.addVis(level, corner, 10.0F);
        }
        ItemCaster caster = ModItems.CASTER_BASIC.get();
        ItemStack gauntlet = new ItemStack(caster);
        caster.setFocus(gauntlet, focus(new FocusMediumPlan(), node(new FocusEffectBreak(), "power", 5)));
        ServerPlayer player = digger(helper, floor.above(), gauntlet);
        IntSupplier size = () -> caster.getArchitectBlocks(gauntlet, level, floor, Direction.UP, player).size();
        CasterManager.toggleMisc(gauntlet, 0);
        helper.assertValueEqual(size.getAsInt(), 1, "after the largest comes the smallest");
        CasterManager.toggleMisc(gauntlet, 0);
        helper.assertValueEqual(size.getAsInt(), 18, "3x3x3 without the air below");
        helper.assertTrue(caster.showAxis(gauntlet, level, player, Direction.UP, Direction.Axis.Y), "all axes at first");
        CasterManager.toggleMisc(gauntlet, 1);
        CasterManager.toggleMisc(gauntlet, 0);
        helper.assertValueEqual(size.getAsInt(), 30, "wider along x");
        helper.assertTrue(caster.showAxis(gauntlet, level, player, Direction.UP, Direction.Axis.X)
                && !caster.showAxis(gauntlet, level, player, Direction.UP, Direction.Axis.Z), "only the arrows of x");

        FocusMediumPlan surface = (FocusMediumPlan) node(new FocusMediumPlan(), "method", 1);
        helper.assertValueEqual(surface.getArchitectBlocks(gauntlet, level, floor, Direction.UP, player).size(), 15, "surface");
        level.setBlockAndUpdate(floor.east(2).above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(floor.west(2), Blocks.DIRT.defaultBlockState());
        helper.assertValueEqual(surface.getArchitectBlocks(gauntlet, level, floor, Direction.UP, player).size(), 13, "neither covered nor other blocks");

        // a pane is the same one after its neighbour is gone
        BlockPos pane = floor.above(2).north(4);
        level.setBlockAndUpdate(pane, Blocks.GLASS_PANE.defaultBlockState());
        level.setBlockAndUpdate(pane.east(), Blocks.GLASS_PANE.defaultBlockState());
        BlockState connected = Block.updateFromNeighbourShapes(level.getBlockState(pane), level, pane);
        level.setBlockAndUpdate(pane.east(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(connected != level.getBlockState(pane) && BlockUtils.isUnchanged(level, pane, connected), "the same pane");
        level.setBlockAndUpdate(pane, Blocks.AIR.defaultBlockState());
        helper.assertFalse(BlockUtils.isUnchanged(level, pane, connected), "no pane");

        player.setXRot(90.0F);
        gauntlet.use(level, player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(70, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, -1, -1), floor.offset(2, 0, 1))) {
                helper.assertTrue(level.getBlockState(pos).isAir(), "broken at " + pos.subtract(floor));
            }
            helper.assertFalse(level.getBlockState(floor.south(2)).isAir(), "no further along z");
            clearItems(helper);
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void focusRift(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        setVis(helper, 100.0F);
        BlockPos wall = centre.east(2);
        for (BlockPos pos : BlockPos.betweenClosed(wall.north(2), wall.offset(3, 2, 2))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockPos chest = wall.offset(1, 0, 0);
        BlockPos fence = wall.offset(2, 1, 0);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(wall.offset(0, 2, 1), Blocks.PISTON.defaultBlockState());
        level.setBlockAndUpdate(fence, Blocks.OAK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(fence.south(), Blocks.OAK_FENCE.defaultBlockState());
        cast(helper, centre, 0.0F, new FocusMediumTouch(), node(new FocusEffectRift(), "depth", 8, "duration", 2));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(wall.offset(0, 2, 1)).is(Blocks.PISTON), "not these");
            helper.assertTrue(level.getBlockState(wall.north(2).above()).is(Blocks.STONE), "3 wide");
            for (int x = 0; x < 4; x++) {
                helper.assertTrue(level.getBlockState(wall.offset(x, 1, 0)).is(ModBlocks.HOLE) && level.getBlockState(wall.offset(x, 0, -1)).is(ModBlocks.HOLE),
                        "open at " + x);
            }
            helper.assertTrue(level.getBlockState(fence).getCollisionShape(level, fence).isEmpty(), "open to walk through");
        });
        helper.runAfterDelay(60, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(centre.north(4), centre.offset(7, 1, 4))) {
                helper.assertFalse(level.getBlockState(pos).is(ModBlocks.HOLE), "closed again");
            }
            helper.assertTrue(level.getBlockState(wall.above()).is(Blocks.STONE), "stone is back");
            helper.assertTrue(level.getBlockState(fence).getValue(BlockStateProperties.SOUTH)
                    && level.getBlockState(fence.south()).getValue(BlockStateProperties.NORTH), "connected fences");
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void focusExchange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        BlockPos stone = centre.east(2).above();
        // the same all around, so that no vis flows in
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                AuraHelper.drainVis(level, stone.offset(x, 0, z), Float.MAX_VALUE, false);
                AuraHelper.addVis(level, stone.offset(x, 0, z), 100.0F);
            }
        }
        BlockPos planks = centre.west(2);
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(planks, Blocks.OAK_PLANKS.defaultBlockState());
        ItemCaster caster = ModItems.CASTER_BASIC.get();
        ItemStack gauntlet = new ItemStack(caster);
        FocusEffectExchange exchange = (FocusEffectExchange) node(new FocusEffectExchange(), "silk", 1);
        helper.assertValueEqual(exchange.getComplexity(), 9, "complexity");
        caster.setFocus(gauntlet, focus(new FocusMediumTouch(), exchange));
        ServerPlayer player = digger(helper, centre, gauntlet);
        player.setShiftKeyDown(true);
        caster.onItemUseFirst(gauntlet, new UseOnContext(level, player, InteractionHand.MAIN_HAND, gauntlet,
                new BlockHitResult(planks.getCenter(), Direction.UP, planks, false)));
        helper.assertTrue(caster.getPickedBlock(gauntlet).is(Items.OAK_PLANKS), "picked planks");
        helper.assertValueEqual(gauntlet.use(level, player, InteractionHand.MAIN_HAND), InteractionResult.PASS, "sneaking does not cast");

        // another one, since that has to cool down now
        ServerPlayer caster2 = digger(helper, centre, gauntlet);
        caster2.setYRot(-90.0F);
        caster2.getInventory().setItem(5, new ItemStack(Items.OAK_PLANKS, 2));
        gauntlet.use(level, caster2, InteractionHand.MAIN_HAND);
        float before = AuraHelper.getVis(level, stone);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(level.getBlockState(stone).is(Blocks.OAK_PLANKS), "planks in place of the stone");
            helper.assertValueEqual(caster2.getInventory().countItem(Items.OAK_PLANKS), 1, "one plank less");
            helper.assertValueEqual(caster2.getInventory().countItem(Items.STONE), 1, "stone by silk touch");
            // 0.5, of which the aura may have regained up to 0.25
            helper.assertTrue(before - AuraHelper.getVis(level, stone) > 0.2F, "vis for the block");
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void focusCloud(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        setVis(helper, 100.0F);
        Cow cow = target(level, EntityType.COW, centre.east());
        EntityPech pech = castByPech(helper, centre, node(new FocusMediumCloud(), "radius", 2, "duration", 5), node(new FocusEffectEarth(), "power", 1));
        AABB around = new AABB(centre).inflate(6.0);
        EntityFocusCloud cloud = level.getEntitiesOfClass(EntityFocusCloud.class, around).getFirst();
        assertClose(helper, cloud.getBbWidth(), 4.0, "as wide as it reaches");
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        cloud.saveWithoutId(saved);
        EntityFocusCloud loaded = new EntityFocusCloud(ModEntities.FOCUS_CLOUD.get(), level);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(loaded.getRadius() == 2.0F && loaded.getDuration() == 5, "the same after loading");
        float[] first = new float[1];
        helper.runAfterDelay(8, () -> {
            first[0] = cow.getHealth();
            helper.assertTrue(first[0] < cow.getMaxHealth(), "hurt in the cloud");
        });
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(cow.getHealth() == first[0], "spared for two seconds");
            cow.discard();
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(cloud.isRemoved(), "gone after five seconds");
            EntityFluxRift rift = rift(helper, TABLE.above(8), 50);
            rift.castFluxCloud(pech);
            List<EntityFocusCloud> clouds = level.getEntitiesOfClass(EntityFocusCloud.class, new AABB(centre).inflate(20.0));
            helper.assertTrue(clouds.size() == 1 && clouds.getFirst().getDuration() >= 25 && clouds.getFirst().getDuration() <= 30, "a cloud of the rift");
            clouds.getFirst().discard();
            rift.discard();
            pech.discard();
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void focusMine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        setVis(helper, 100.0F);
        Cow cow = target(level, EntityType.COW, centre);
        EntityPech pech = castByPech(helper, centre, node(new FocusMediumMine(), "target", 1), node(new FocusEffectEarth(), "power", 3));
        pech.setPos(Vec3.atBottomCenterOf(centre.west(4))); // a friend of its own mine
        EntityPech other = castByPech(helper, centre.east(4), new FocusMediumMine(), node(new FocusEffectEarth(), "power", 3));
        List<EntityFocusMine> mines = level.getEntitiesOfClass(EntityFocusMine.class, new AABB(centre).inflate(6.0));
        helper.assertValueEqual(mines.size(), 2, "mines");
        helper.assertFalse(mines.get(1).isArmed(), "not armed in the air");
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth() && mines.stream().allMatch(mine -> mine.isAlive() && mine.isArmed()),
                    "a cow is no friend, and the other mine is too far away");
            helper.assertTrue(mines.stream().allMatch(mine -> mine.getY() > centre.getY() - 0.2 && mine.getY() < centre.getY() + 0.5), "they hover above the ground");
            cow.setPos(Vec3.atBottomCenterOf(centre.east(4)));
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "the mine went off");
            helper.assertValueEqual(mines.stream().filter(Entity::isRemoved).count(), 1L, "once");
            mines.forEach(Entity::discard);
            pech.discard();
            other.discard();
            cow.discard();
            fluidFloor(helper);
            helper.succeed();
        });
    }

    private static void spellBat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        setVis(helper, 100.0F);
        Cow cow = target(level, EntityType.COW, centre.east(4));
        EntityPech pech = castByPech(helper, centre, new FocusMediumSpellBat(), node(new FocusEffectEarth(), "power", 1));
        EntitySpellBat bat = level.getEntitiesOfClass(EntitySpellBat.class, new AABB(centre).inflate(6.0)).getFirst();
        helper.assertFalse(bat.isFriendly(), "after enemies");
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "bitten");
            helper.assertTrue(bat.getHealth() <= bat.getMaxHealth() - 1.0F, "a bite costs it some life");
        }).thenExecute(() -> {
            bat.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, bat.getBoundingBox().inflate(3.0)).isEmpty(), "no drops");
            bat.discard();
            pech.discard();
            cow.discard();
            fluidFloor(helper);
        }).thenSucceed();
    }

    private static void cultistGear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (var item : List.of(ModItems.CRIMSON_ROBE_HELM, ModItems.CRIMSON_ROBE_CHEST, ModItems.CRIMSON_ROBE_LEGS, ModItems.CRIMSON_BOOTS)) {
            ItemCultistRobeArmor armor = item.get();
            helper.assertValueEqual(armor.getWarp(new ItemStack(armor), player), 1, "warp of " + item.getId());
            helper.assertValueEqual(armor.getVisDiscount(new ItemStack(armor), player), 1, "discount of " + item.getId());
        }
        BlockPos centre = fluidFloor(helper);
        Cow cow = spawn(helper.getLevel(), EntityType.COW, centre);
        ItemStack blade = new ItemStack(ModItems.CRIMSON_BLADE.get());
        blade.getItem().hurtEnemy(blade, cow, spawn(helper.getLevel(), EntityType.PIG, centre));
        helper.assertTrue(cow.hasEffect(MobEffects.WEAKNESS) && cow.hasEffect(MobEffects.HUNGER), "the blade weakens and starves");
        blade.setDamageValue(5);
        player.tickCount = 20;
        blade.getItem().inventoryTick(blade, helper.getLevel(), player, null);
        helper.assertValueEqual(blade.getDamageValue(), 4, "and mends");
        helper.succeed();
    }

    private static <T extends Mob> T cultist(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T mob = spawn(helper.getLevel(), type, pos);
        EventHooks.finalizeMobSpawn(mob, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
        return mob;
    }

    private static void cultists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityCultistKnight knight = cultist(helper, ModEntities.CULTIST_KNIGHT.get(), centre);
        EntityCultistKnight other = cultist(helper, ModEntities.CULTIST_KNIGHT.get(), centre.east(3));
        EntityCultistCleric cleric = cultist(helper, ModEntities.CULTIST_CLERIC.get(), centre.west(3));
        EntityCultistLeader leader = cultist(helper, ModEntities.CULTIST_LEADER.get(), centre.north(3));
        helper.assertTrue(knight.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CRIMSON_PLATE_CHEST) && !knight.getMainHandItem().isEmpty(), "knight");
        helper.assertTrue(cleric.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CRIMSON_ROBE_HELM), "cleric");
        helper.assertTrue(leader.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CRIMSON_PRAETOR_LEGS), "praetor");
        helper.assertTrue(leader.isAlliedTo(knight) && knight.isAlliedTo(leader) && !knight.canAttack(cleric) && !leader.canAttack(knight), "one cult");
        Cow cow = spawn(level, EntityType.COW, centre.south(3));
        run(knight, 1); // what happens in tick 0 goes unnoticed
        knight.hurtServer(level, level.damageSources().mobAttack(cow), 1.0F);
        run(knight, 4);
        helper.assertTrue(knight.getTarget() == cow && other.getTarget() == cow && cleric.getTarget() == cow, "all of them take revenge");

        cleric.setHomeTo(centre.west(3), 8);
        cleric.setRitualist(true);
        helper.assertFalse(cleric.removeWhenFarAway(1.0E6), "a ritual goes on without anybody");
        cleric.hurtServer(level, level.damageSources().mobAttack(cow), 1.0F);
        helper.assertFalse(cleric.isRitualist(), "until somebody disturbs it");

        leader.hurtServer(level, level.damageSources().mobAttack(cow), 1000.0F);
        helper.assertTrue(leader.isAlive() && leader.getAnger() == 200 && leader.hasEffect(MobEffects.STRENGTH), "one hit only makes the praetor furious");
        for (int i = 0; i < 40; i++) {
            run(leader, 1);
        }
        helper.assertTrue(knight.hasEffect(MobEffects.REGENERATION), "the praetor heals those around");
        helper.succeed();
    }

    private static void golemOrb(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityCultistLeader leader = cultist(helper, ModEntities.CULTIST_LEADER.get(), centre.west(5));
        Cow cow = spawn(level, EntityType.COW, centre.east(3));
        cow.setNoAi(true);
        EntityGolemOrb orb = new EntityGolemOrb(level, leader, cow, true);
        orb.shoot(1.0, 1.0, 0.0, 0.66F, 0.0F); // not at the cow: it finds its way
        level.addFreshEntity(orb);
        run(orb, 200);
        helper.assertTrue(orb.isRemoved(), "the lightning is gone");
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), leader.getAttributeValue(Attributes.ATTACK_DAMAGE), "what the cow got");
        EntityGolemOrb second = new EntityGolemOrb(level, leader, cow, false);
        level.addFreshEntity(second);
        cow.setYHeadRot(90.0F);
        second.hurtServer(level, level.damageSources().mobAttack(cow), 1.0F);
        helper.assertTrue(second.getDeltaMovement().distanceTo(cow.getLookAngle().scale(0.9)) < 0.01, "it goes where the one who hits it looks");
        helper.succeed();
    }

    private static List<EntityCultist> cultistsAt(ServerLevel level, BlockPos centre) {
        return level.getEntitiesOfClass(EntityCultist.class, new AABB(centre).inflate(32.0));
    }

    private static void lesserPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityCultistPortalLesser portal = spawn(level, ModEntities.CULTIST_PORTAL_LESSER.get(), centre);
        run(portal, 200);
        helper.assertTrue(!portal.isActive() && cultistsAt(level, centre).isEmpty(), "it sleeps while nobody is near");
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre.east(5)));
        level.addFreshEntity(player);
        try {
            run(portal, 120);
            helper.assertTrue(portal.isActive(), "somebody woke it up");
            helper.assertFalse(cultistsAt(level, centre).isEmpty(), "cultists come");
            helper.assertTrue(portal.getHealth() < portal.getMaxHealth(), "each costs it something");
            int most = level.getDifficulty() == Difficulty.HARD ? 6 : level.getDifficulty() == Difficulty.NORMAL ? 4 : 2;
            for (int i = 0; i < 600; i++) {
                portal.setHealth(portal.getMaxHealth());
                run(portal, 1);
            }
            helper.assertValueEqual(cultistsAt(level, centre).size(), most, "but not without an end");
        } finally {
            player.discard();
        }
        portal.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        helper.assertTrue(portal.getActiveEffects().isEmpty() && !portal.isPushable(), "it is no living thing");
        helper.succeed();
    }

    private static void greaterPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityCultistPortalGreater portal = spawn(level, ModEntities.CULTIST_PORTAL_GREATER.get(), centre);
        run(portal, 201);
        // sic: 1.12 rounds towards zero
        BlockPos from = new BlockPos((int) portal.getX(), centre.getY(), (int) portal.getZ());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState banner = level.getBlockState(from.offset(-side.getStepX() * 6, 0, side.getStepZ() * 6));
            helper.assertTrue(banner.is(ModBlocks.BANNER_CRIMSON_CULT.get()), "banner " + side);
            helper.assertValueEqual(banner.getValue(BlockBannerTC.FACING), switch (side) {
                case NORTH -> 8;
                case WEST -> 12;
                case EAST -> 4;
                default -> 0;
            }, "it looks to the " + side);
        }
        helper.assertTrue(BlockPos.betweenClosedStream(centre.offset(-5, 0, -5), centre.offset(5, 0, 5))
                .anyMatch(pos -> level.getBlockState(pos).getBlock() instanceof BlockLoot), "some loot");
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre.east(5)));
        level.addFreshEntity(player);
        List<EntityCultistLeader> leaders = List.of();
        try {
            for (int i = 0; i < 12000 && leaders.isEmpty(); i++) {
                run(portal, 1);
                cultistsAt(level, centre).forEach(Entity::discard);
                leaders = level.getEntitiesOfClass(EntityCultistLeader.class, new AABB(centre).inflate(32.0));
            }
        } finally {
            player.discard();
        }
        helper.assertValueEqual(leaders.size(), 1, "a praetor comes at the end");
        portal.kill(level);
        helper.assertFalse(level.getEntitiesOfClass(EntitySpecialItem.class, new AABB(centre).inflate(8.0),
                item -> item.getItem().is(ModItems.PRIMORDIAL_PEARL)).isEmpty(), "the pearl");
        clearItems(helper);
        helper.succeed();
    }

    private static void crimsonRites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 60; i++) {
            spawn(level, ModEntities.CULTIST_KNIGHT.get(), centre).hurtServer(level, level.damageSources().playerAttack(player), 1000.0F);
        }
        int books = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(8.0), item -> item.getItem().is(ModItems.CURIO_RITES))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(books > 2 && books < 40, "one in four has the book, of 60: " + books); // chance to fail under 1 : 20000
        clearItems(helper);

        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(novice(helper));
        helper.assertFalse(knowledge.isResearchKnown("CrimsonRites"), "nobody is born with it");
        helper.assertTrue(ResearchCategories.getResearch(player, "CrimsonRites") != null
                && ResearchCategories.getResearch(player, "!CrimsonCultist") != null, "research");
        helper.assertTrue(TheorycraftManager.aids.values().stream().anyMatch(aid -> aid.getAidObject() == EntityCultistPortalLesser.class), "aid");
        helper.succeed();
    }

    private static void warpPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-24, -1, -24), centre.offset(24, -1, 24))) {
            level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre));
        List<EntityCultistPortalLesser> portals = List.of();
        for (int i = 0; i < 40 && portals.isEmpty(); i++) {
            WarpEvents.event(player, 88, 10);
            portals = level.getEntitiesOfClass(EntityCultistPortalLesser.class, new AABB(centre).inflate(30.0));
        }
        helper.assertValueEqual(portals.size(), 1, "a portal opens nearby");
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-24, -1, -24), centre.offset(24, -1, 24))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        portals.getFirst().discard();
        level.setBlockAndUpdate(centre.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        helper.assertFalse(WorldGenSurface.portal(level, centre), "not on grass");
        level.setBlockAndUpdate(centre.below(), Blocks.SAND.defaultBlockState());
        helper.assertTrue(WorldGenSurface.portal(level, centre), "on sand");
        level.setBlockAndUpdate(centre.below(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private static void banner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(TABLE);
        level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
        ItemStack blue = new ItemStack(ModBlocks.BANNERS.get(DyeColor.BLUE).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, blue);
        blue.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos.south()), Direction.NORTH, pos.south(), false)));
        BlockState state = level.getBlockState(pos);
        helper.assertTrue(state.getBlock() instanceof BlockBannerTC && state.getValue(BlockBannerTC.WALL), "it hangs on the wall");
        helper.assertValueEqual(state.getValue(BlockBannerTC.FACING), 8, "to the north");
        TileBanner banner = (TileBanner) level.getBlockEntity(pos);

        ItemStack phial = ModItems.PHIAL.get().makeStack(Aspect.FIRE);
        player.setItemInHand(InteractionHand.MAIN_HAND, phial);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.gameMode.useItemOn(player, level, phial, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(banner.aspect == Aspect.FIRE && phial.isEmpty(), "painted with the phial");
        List<ItemStack> drops = Block.getDrops(state, level, pos, banner);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().get(ModDataComponents.ASPECT_FILTER) == Aspect.FIRE, "the item keeps it");
        ItemStack picked = state.getCloneItemStack(level, pos, false);
        helper.assertTrue(picked.is(ModBlocks.BANNERS.get(DyeColor.BLUE).asItem()), "picks the blue one");
        helper.assertTrue(picked.get(ModDataComponents.ASPECT_FILTER) == Aspect.FIRE, "with its aspect");
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(banner.aspect == null, "wiped");
        banner.aspect = Aspect.FIRE;
        ItemStack full = ModItems.PHIAL.get().makeStack(Aspect.WATER);
        player.setItemInHand(InteractionHand.MAIN_HAND, full);
        player.gameMode.useItemOn(player, level, full, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(banner.aspect == null && full.getCount() == 1, "wiped with a phial in hand");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.south(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private static void guardian(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityEldritchGuardian guardian = cultist(helper, ModEntities.ELDRITCH_GUARDIAN.get(), centre);
        guardian.hurtServer(level, level.damageSources().magic(), 10.0F);
        assertClose(helper, guardian.getHealth(), 45.0, "magic does half");
        EntityEldritchCrab crab = cultist(helper, ModEntities.ELDRITCH_CRAB.get(), centre.east(3));
        helper.assertTrue(!guardian.canAttack(crab) && crab.canAttack(guardian), "a guardian spares its kind");
        helper.assertFalse(guardian.checkSpawnRules(level, EntitySpawnReason.NATURAL) && new EntityEldritchGuardian(ModEntities.ELDRITCH_GUARDIAN.get(), level)
                .checkSpawnRules(level, EntitySpawnReason.NATURAL), "one for a place");
        crab.discard();
        EntityCultistKnight knight = cultist(helper, ModEntities.CULTIST_KNIGHT.get(), centre.east(3));
        helper.assertTrue(guardian.canAttack(knight) && knight.canAttack(guardian), "no friends of the cult");
        guardian.setRemainingFireTicks(1000);
        for (int i = 0; i < 200 && !knight.isOnFire(); i++) {
            knight.invulnerableTime = 0;
            knight.setHealth(knight.getMaxHealth());
            guardian.doHurtTarget(level, knight);
        }
        helper.assertTrue(knight.isOnFire(), "a burning guardian sets fire to what it strikes");
        knight.discard();

        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre.south(4)));
        for (int i = 0; i < 100; i++) {
            guardian.performRangedAttack(player, 1.0F);
        }
        int thrown = level.getEntitiesOfClass(EntityEldritchOrb.class, new AABB(centre).inflate(8.0)).size();
        helper.assertTrue(thrown > 60 && thrown < 99, "orbs: " + thrown);
        helper.assertTrue(ThaumcraftCapabilities.getWarp(player).temporary() >= 100 - thrown, "the rest were screams");
        level.getEntitiesOfClass(EntityEldritchOrb.class, new AABB(centre).inflate(8.0)).forEach(Entity::discard);

        Cow cow = spawn(level, EntityType.COW, centre.south(4));
        Cow near = spawn(level, EntityType.COW, centre.south(4).east());
        Mob zombie = spawn(level, ModEntities.BRAINY_ZOMBIE.get(), centre.south(4).west());
        cow.setNoAi(true);
        EntityEldritchOrb orb = new EntityEldritchOrb(level, guardian, true, 0.0);
        orb.shoot(cow.getX() - orb.getX(), cow.getY(0.5) - orb.getY(), cow.getZ() - orb.getZ(), 1.1F, 0.0F);
        level.addFreshEntity(orb);
        run(orb, 10);
        helper.assertTrue(orb.isRemoved(), "it burst");
        for (Cow hit : List.of(cow, near)) {
            assertClose(helper, hit.getMaxHealth() - hit.getHealth(), 7.0 * 0.666, "all around");
            helper.assertTrue(hit.hasEffect(MobEffects.WEAKNESS), "weak");
        }
        helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "not the undead");
        helper.succeed();
    }

    private static void outerLands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        assertClose(helper, cultist(helper, ModEntities.ELDRITCH_GUARDIAN.get(), centre).getAbsorptionAmount(), 0.0, "no shield here");
        ModConfig.OUTER_DIM.set(level.dimension().identifier().toString());
        try {
            EntityEldritchGuardian guardian = cultist(helper, ModEntities.ELDRITCH_GUARDIAN.get(), centre);
            assertClose(helper, guardian.getAbsorptionAmount(), 25.0, "half its health as a shield");
            guardian.setAbsorptionAmount(3.0F);
            run(guardian, 50);
            assertClose(helper, guardian.getAbsorptionAmount(), 5.0, "it grows back");
            ServerPlayer player = player(helper);
            player.setPos(Vec3.atBottomCenterOf(centre.above(2)));
            player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(centre.below()));
            FocusPackage rift = new FocusPackage(player);
            FocusEffectRift effect = new FocusEffectRift();
            effect.initialize();
            effect.setPackage(rift);
            rift.world = level;
            helper.assertFalse(effect.execute(new BlockHitResult(Vec3.atCenterOf(centre.below()), Direction.UP, centre.below(), false), null, 1.0F, 0), "no holes there");
        } finally {
            ModConfig.OUTER_DIM.set("thaumcraft:outer_lands");
        }
        helper.succeed();
    }

    private static void crab(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre));
        player.setInvulnerable(false); // a FakePlayer is, and mobs ignore whoever is
        EntityEldritchCrab crab = spawn(level, ModEntities.ELDRITCH_CRAB.get(), centre.above(3));
        crab.setHelm(true);
        helper.assertValueEqual(crab.getArmorValue(), 5, "armor of the helm");
        crab.setTarget(player);
        crab.setPos(player.getX(), player.getY() + 1.4, player.getZ());
        run(crab, 1);
        helper.assertFalse(crab.isPassenger(), "not with a helm");
        crab.setHealth(11.0F);
        crab.hurtServer(level, level.damageSources().generic(), 5.0F);
        helper.assertTrue(!crab.hasHelm() && crab.getArmorValue() == 0, "it breaks at half health");
        crab.setPos(player.getX(), player.getY() + 1.4, player.getZ());
        crab.setOnGround(false);
        run(crab, 1);
        helper.assertTrue(crab.getVehicle() == player || !player.isVehicle(), "on the head");
        for (int i = 0; i < 50 && !crab.isPassenger(); i++) { // one in five lets go at once
            crab.setPos(player.getX(), player.getY() + 1.4, player.getZ());
            run(crab, 1);
        }
        helper.assertTrue(player.getFirstPassenger() == crab, "a player is no obstacle");
        player.positionRider(crab);
        assertClose(helper, crab.getY() - player.getY(), 1.8 * 0.75 + 0.5, "height on the head");
        for (int i = 0; i < 2000 && crab.isPassenger(); i++) {
            run(crab, 1);
        }
        helper.assertTrue(!crab.isPassenger() && !player.isVehicle(), "it lets go");
        crab.discard();

        EntityEldritchCrab rider = spawn(level, ModEntities.ELDRITCH_CRAB.get(), centre.above(3));
        Cow cow = spawn(level, EntityType.COW, centre.east(4));
        rider.setTarget(cow);
        for (int i = 0; i < 50 && !rider.isPassenger(); i++) {
            rider.setPos(cow.getX(), cow.getY() + 1.2, cow.getZ());
            run(rider, 1);
        }
        helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "it bites who it sits on");
        helper.succeed();
    }

    private static void husk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        for (int i = 0; i < 20; i++) {
            EntityInhabitedZombie husk = cultist(helper, ModEntities.INHABITED_ZOMBIE.get(), centre);
            helper.assertTrue(husk.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CRIMSON_PLATE_HELM), "a knight once");
            husk.hurtServer(level, level.damageSources().playerAttack(helper.makeMockPlayer(GameType.SURVIVAL)), 1000.0F);
            run(husk, 1);
            helper.assertTrue(husk.isRemoved(), "no body");
        }
        List<EntityEldritchCrab> crabs = level.getEntitiesOfClass(EntityEldritchCrab.class, new AABB(centre).inflate(4.0));
        helper.assertTrue(crabs.size() == 20 && crabs.stream().allMatch(EntityEldritchCrab::hasHelm), "the crabs are left: " + crabs.size());
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(4.0)).isEmpty(), "and nothing else");
        helper.assertFalse(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(centre).inflate(4.0)).isEmpty(), "but experience");
        for (EntityType<?> type : List.of(ModEntities.BRAINY_ZOMBIE.get(), ModEntities.GIANT_BRAINY_ZOMBIE.get(), ModEntities.INHABITED_ZOMBIE.get(), ModEntities.ELDRITCH_GUARDIAN.get())) {
            helper.assertTrue(type.builtInRegistryHolder().is(EntityTypeTags.UNDEAD), "undead: " + type);
        }
        level.getEntitiesOfClass(ExperienceOrb.class, new AABB(centre).inflate(4.0)).forEach(Entity::discard);
        helper.succeed();
    }

    private static void eldritchGolem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityEldritchGolem golem = cultist(helper, ModEntities.ELDRITCH_GOLEM.get(), centre);
        run(golem, 101);
        level.setBlockAndUpdate(centre.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(golem.blockPosition(), Blocks.SHORT_GRASS.defaultBlockState());
        run(golem, 1);
        helper.assertTrue(level.isEmptyBlock(golem.blockPosition()), "it tramples what is soft");
        Cow cow = spawn(level, EntityType.COW, centre.south(5));
        cow.setNoAi(true);
        golem.hurtServer(level, level.damageSources().mobAttack(cow), 1000.0F);
        helper.assertTrue(golem.isHeadless() && golem.isAlive(), "it only loses its head");
        assertClose(helper, golem.getEyeHeight(), 3.33, "eyes without a head");
        helper.assertFalse(level.isEmptyBlock(centre.below()), "the blast breaks nothing");
        helper.assertFalse(golem.hurtServer(level, level.damageSources().mobAttack(cow), 1000.0F), "then nothing hurts it for a while");
        golem.performRangedAttack(cow, 1.0F);
        helper.assertTrue(level.getEntitiesOfClass(EntityGolemOrb.class, new AABB(centre).inflate(8.0)).isEmpty(), "not charged");
        golem.setNoAi(true);
        run(golem, 150);
        for (int i = 0; i < 20; i++) {
            golem.performRangedAttack(cow, 1.0F);
        }
        int orbs = level.getEntitiesOfClass(EntityGolemOrb.class, new AABB(centre).inflate(8.0)).size();
        helper.assertTrue(orbs >= 8 && orbs <= 10, "one charge is good for some orbs: " + orbs);
        golem.setHealth(20.0F);
        golem.invulnerableTime = 0;
        golem.hurtServer(level, level.damageSources().mobAttack(cow), 1000.0F);
        helper.assertTrue(golem.isDeadOrDying(), "the second time it dies");
        helper.succeed();
    }

    private static void warden(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        EntityEldritchWarden warden = cultist(helper, ModEntities.ELDRITCH_WARDEN.get(), centre);
        Cow cow = spawn(level, EntityType.COW, centre.south(6));
        cow.setNoAi(true);
        assertClose(helper, warden.getAbsorptionAmount(), 264.0, "shield");
        helper.assertFalse(warden.hurtServer(level, level.damageSources().mobAttack(cow), 10.0F), "it is still coming out");
        warden.setNoAi(true);
        run(warden, 150);
        helper.assertTrue(level.getBlockState(centre).is(ModBlocks.EFFECT_SAP), "it leaves sap");
        warden.setPos(Vec3.atBottomCenterOf(centre.east(5)));
        warden.setAbsorptionAmount(5.0F);
        helper.assertTrue(warden.hurtServer(level, level.damageSources().mobAttack(cow), 30.0F), "now it can be hurt");
        warden.aiStep();
        helper.assertValueEqual(warden.blockPosition(), centre, "back home");
        helper.assertFalse(warden.hurtServer(level, level.damageSources().mobAttack(cow), 30.0F), "nothing hurts it there");
        run(warden, 150);
        long sap = BlockPos.betweenClosedStream(centre.offset(-7, 0, -7), centre.offset(7, 0, 7)).filter(pos -> level.getBlockState(pos).is(ModBlocks.EFFECT_SAP)).count();
        helper.assertTrue(sap > 40, "sap all around: " + sap);
        warden.setAbsorptionAmount(0.0F);
        warden.invulnerableTime = 0;
        helper.assertTrue(warden.hurtServer(level, level.damageSources().mobAttack(cow), 30.0F), "it is over");
        run(warden, 1);
        warden.invulnerableTime = 0;
        helper.assertTrue(warden.hurtServer(level, level.damageSources().mobAttack(cow), 30.0F), "and does not happen again");
        helper.assertFalse(warden.canAttack(cultist(helper, ModEntities.ELDRITCH_GUARDIAN.get(), centre.north(5))), "its guards are safe");
        helper.succeed();
    }

    private static void giantTaintacle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<EntityTaintacleGiant> giants = List.of(spawn(level, ModEntities.TAINTACLE_GIANT.get(), centre), spawn(level, ModEntities.TAINTACLE_GIANT.get(), centre.east(4)));
        for (EntityTaintacleGiant giant : giants) {
            giant.hurtServer(level, level.damageSources().playerAttack(player), 100.0F);
            assertClose(helper, giant.getHealth(), 140.0, "no more than 35 at once");
            helper.assertTrue(giant.getAnger() == 200 && giant.hasEffect(MobEffects.STRENGTH), "but furious");
            giant.setHealth(1.0F);
            giant.invulnerableTime = 0;
            giant.hurtServer(level, level.damageSources().playerAttack(player), 100.0F);
            helper.assertTrue(giant.isDeadOrDying(), "dead");
            boolean last = giant == giants.getLast();
            if (!last) {
                giant.discard();
            }
            helper.assertTrue(last != level.getEntitiesOfClass(EntitySpecialItem.class, new AABB(centre).inflate(12.0), item -> item.getItem().is(ModItems.PRIMORDIAL_PEARL)).isEmpty(),
                    "the last one has the pearl");
        }
        clearItems(helper);
        helper.succeed();
    }

    private static void mistGuardians(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-24, -1, -24), centre.offset(24, -1, 24))) {
            level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        ServerPlayer player = player(helper);
        player.setPos(Vec3.atBottomCenterOf(centre));
        player.setInvulnerable(false); // a FakePlayer is, and mobs ignore whoever is
        int found = 0;
        for (int i = 0; i < 20; i++) {
            WarpEvents.event(player, 100, 60);
            List<EntityEldritchGuardian> guardians = level.getEntitiesOfClass(EntityEldritchGuardian.class, new AABB(centre).inflate(30.0));
            helper.assertTrue(guardians.size() <= 4 && guardians.stream().allMatch(guardian -> guardian.getTarget() == player), "four at most, all after the player");
            found += guardians.size();
            guardians.forEach(Entity::discard);
        }
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-24, -1, -24), centre.offset(24, -1, 24))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.assertTrue(found > 0, "guardians in the mist");
        helper.succeed();
    }

    /** Vanilla fires this around the tick, and {@link #run} does not. */
    private static void champion(Mob mob, int ticks) {
        for (int i = 0; i < ticks; i++) {
            mob.tickCount++;
            EventHooks.fireEntityTickPre(mob);
        }
    }

    private static Monster champion(GameTestHelper helper, ChampionModifier modifier, BlockPos pos) {
        Zombie zombie = spawn(helper.getLevel(), EntityType.ZOMBIE, pos);
        while (ChampionModifier.of(zombie) != null) { // now and then one comes as a champion
            zombie.discard();
            zombie = spawn(helper.getLevel(), EntityType.ZOMBIE, pos);
        }
        zombie.setBaby(false);
        zombie.setNoAi(true);
        EntityUtils.makeChampion(zombie, modifier);
        return zombie;
    }

    private static boolean strike(Entity victim, LivingEntity attacker, float damage) {
        victim.invulnerableTime = 0;
        return victim.hurtServer((ServerLevel) victim.level(), attacker.damageSources().mobAttack(attacker), damage);
    }

    private static void championDefence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Cow cow = spawn(level, EntityType.COW, centre.south(3));
        Zombie plain = spawn(level, EntityType.ZOMBIE, centre.east(3));
        strike(plain, cow, 10.0F);
        Monster armored = champion(helper, ChampionModifier.ARMORED, centre);
        assertClose(helper, armored.getMaxHealth(), 120.0, "health of a champion");
        helper.assertValueEqual(armored.getCustomName().getString(), "Armored Zombie", "name");
        armored.setHealth(100.0F);
        strike(armored, cow, 10.0F);
        assertClose(helper, 100.0 - armored.getHealth(), (20.0 - plain.getHealth()) * 0.76, "armor");
        armored.discard();

        Monster spined = champion(helper, ChampionModifier.SPINED, centre);
        strike(spined, cow, 1.0F);
        helper.assertTrue(cow.getHealth() <= 9.0F && cow.getHealth() >= 7.0F, "spines hurt: " + cow.getHealth());
        spined.discard();

        Monster infested = champion(helper, ChampionModifier.INFESTED, centre);
        for (int i = 0; i < 40; i++) {
            strike(infested, cow, 0.1F);
        }
        List<EntityTaintCrawler> crawlers = level.getEntitiesOfClass(EntityTaintCrawler.class, new AABB(centre).inflate(4.0));
        helper.assertTrue(crawlers.size() > 4 && crawlers.size() < 30, "crawlers of 40 hits: " + crawlers.size());
        crawlers.forEach(Entity::discard);
        infested.discard();

        Monster warded = champion(helper, ChampionModifier.WARDED, centre);
        assertClose(helper, warded.getAbsorptionAmount(), 10.0, "half of its own health");
        warded.setAbsorptionAmount(3.0F);
        champion(warded, 100);
        assertClose(helper, warded.getAbsorptionAmount(), 7.0, "the ward grows back");
        champion(warded, 1000);
        assertClose(helper, warded.getAbsorptionAmount(), 10.0, "but no higher");
        warded.discard();

        Monster undying = champion(helper, ChampionModifier.UNDYING, centre);
        undying.setHealth(50.0F);
        champion(undying, 100);
        assertClose(helper, undying.getHealth(), 55.0, "heals");
        undying.discard();
        helper.succeed();
    }

    private static void championAttack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Husk victim = spawn(level, EntityType.HUSK, centre.east(3));
        victim.setNoAi(true);
        for (var kind : Map.of(ChampionModifier.GRIM, MobEffects.WITHER, ChampionModifier.SICKLY, MobEffects.HUNGER, ChampionModifier.VENOMOUS, MobEffects.POISON).entrySet()) {
            Monster boss = champion(helper, kind.getKey(), centre);
            LivingEntity fragile = kind.getKey() == ChampionModifier.VENOMOUS ? spawn(level, ModEntities.PECH.get(), centre.west(3)) : victim;
            for (int i = 0; i < 40; i++) {
                fragile.setHealth(20.0F);
                strike(fragile, boss, 0.5F);
                player.setHealth(20.0F);
                strike(player, boss, 0.5F);
            }
            helper.assertTrue(fragile.hasEffect(kind.getValue()), kind.getKey() + " to a monster");
            helper.assertTrue(player.hasEffect(kind.getValue()), kind.getKey() + " to a player");
            player.removeAllEffects();
            boss.discard();
            if (fragile != victim) {
                fragile.discard();
            }
        }
        Monster vampiric = champion(helper, ChampionModifier.VAMPIRIC, centre);
        vampiric.setHealth(50.0F);
        victim.setHealth(20.0F);
        strike(victim, vampiric, 10.0F);
        assertClose(helper, vampiric.getHealth(), 55.0, "drinks half of it");
        vampiric.discard();
        Monster bold = champion(helper, ChampionModifier.BOLD, centre);
        assertClose(helper, bold.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.23 * 1.3, "speed");
        assertClose(helper, bold.getAttributeValue(Attributes.ATTACK_DAMAGE), 9.0, "three times the damage");
        bold.discard();
        Monster mighty = champion(helper, ChampionModifier.MIGHTY, centre);
        assertClose(helper, mighty.getAttributeValue(Attributes.ATTACK_DAMAGE), 27.0, "nine times the damage");
        mighty.discard();
        helper.succeed();
    }

    private static void championSpawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        Zombie zombie = spawn(level, EntityType.ZOMBIE, centre);
        int best = level.getDifficulty() == Difficulty.HARD ? 2 : level.getDifficulty() == Difficulty.EASY ? -2 : 0;
        helper.assertTrue(EntityEvents.isChampion(level, zombie, 0, best) && !EntityEvents.isChampion(level, zombie, 0, best + 1), "one in a hundred");
        helper.assertTrue(EntityEvents.isChampion(level, zombie, 3, best + 2) && !EntityEvents.isChampion(level, zombie, 3, best + 3), "three in a hundred");
        ModConfig.ALLOW_CHAMPION_MOBS.set(false);
        try {
            helper.assertTrue(EntityEvents.isChampion(level, zombie, 3, -2) && !EntityEvents.isChampion(level, zombie, 3, -1), "not without the option");
        } finally {
            ModConfig.ALLOW_CHAMPION_MOBS.set(true);
        }
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(9.0);
        helper.assertFalse(EntityEvents.isChampion(level, zombie, 3, best), "too weak");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Set<ChampionModifier> seen = EnumSet.noneOf(ChampionModifier.class);
        for (int i = 0; i < 60; i++) {
            EntityTaintacleGiant giant = ModEntities.TAINTACLE_GIANT.get().create(level, EntitySpawnReason.EVENT);
            giant.setPos(Vec3.atBottomCenterOf(centre));
            EventHooks.finalizeMobSpawn(giant, level, level.getCurrentDifficultyAt(centre), EntitySpawnReason.EVENT, null);
            level.addFreshEntity(giant);
            ChampionModifier modifier = ChampionModifier.of(giant);
            helper.assertTrue(modifier != null && giant.isPersistenceRequired(), "each giant is a champion");
            seen.add(modifier);
            assertClose(helper, giant.getMaxHealth(), 275.0, "health");
            helper.assertValueEqual(giant.getName().getString(), modifier.getName().getString() + " Giant Taintacle", "name");
            giant.setHealth(1.0F);
            giant.setAbsorptionAmount(0.0F);
            giant.hurtServer(level, level.damageSources().playerAttack(player), 30.0F);
            helper.assertTrue(giant.isDeadOrDying(), "dead");
            giant.discard();
            int bags = level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(12.0), item -> item.getItem().getItem() instanceof ItemLootBag).stream()
                    .mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertValueEqual(bags, modifier == ChampionModifier.TAINTED ? 0 : 1, "loot bags of " + modifier);
            clearItems(helper);
        }
        helper.assertTrue(seen.size() > 8, "of all kinds: " + seen);
        level.getEntitiesOfClass(ExperienceOrb.class, new AABB(centre).inflate(12.0)).forEach(Entity::discard);
        helper.succeed();
    }

    private static boolean attacks(PathfinderMob mob) {
        return mob.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof EntityCritterAIAttackMelee);
    }

    private static void taintedCreature(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Cow cow = spawn(level, EntityType.COW, centre);
        cow.addEffect(new MobEffectInstance(ModMobEffects.FLUX_TAINT, 10000));
        Pig other = spawn(level, EntityType.PIG, centre.east(4));
        strike(cow, other, 1.0F);
        run(cow, 5);
        helper.assertTrue(ChampionModifier.of(cow) == null && !attacks(cow), "a cow in panic");
        cow.setHealth(1.9F);
        for (int i = 0; i < 40 && ChampionModifier.of(cow) == null; i++) {
            strike(cow, other, 0.01F);
        }
        helper.assertTrue(ChampionModifier.of(cow) == ChampionModifier.TAINTED && cow.isAlive() && attacks(cow), "the taint takes it");
        helper.assertTrue(cow.getMaxHealth() == 35.0F && cow.getHealth() > 26.0F, "and makes it stronger: " + cow.getHealth());
        cow.setHealth(20.0F);
        ModMobEffects.FLUX_TAINT.get().applyEffectTick(level, cow, 0);
        assertClose(helper, cow.getHealth(), 21.0, "taint heals it now");
        other.discard();

        Husk husk = spawn(level, EntityType.HUSK, centre.south(3));
        husk.setNoAi(true);
        // vanilla looks for a way to attack once in 20 ticks of the world, which stands still here: it has to be on its feet the first time
        cow.setPos(Vec3.atBottomCenterOf(centre));
        cow.setDeltaMovement(0.0, -0.1, 0.0);
        cow.setOnGround(true);
        cow.setTarget(husk);
        for (int i = 0; i < 200 && husk.getHealth() == husk.getMaxHealth(); i++) {
            run(cow, 1);
        }
        float bite = husk.getMaxHealth() - husk.getHealth();
        husk.discard();
        ServerPlayer player = player(helper);
        player.setInvulnerable(false); // a FakePlayer is, and mobs ignore whoever is
        player.setPos(Vec3.atBottomCenterOf(centre.south(3)));
        level.addFreshEntity(player);
        run(cow, 60);
        boolean angry = cow.getTarget() == player;
        player.discard(); // nothing hurts a FakePlayer
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        cow.saveWithoutId(saved);
        cow.discard();
        Cow loaded = EntityType.COW.create(level, EntitySpawnReason.LOAD);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        loaded.setUUID(UUID.randomUUID());
        level.addFreshEntity(loaded);
        boolean still = attacks(loaded);
        loaded.discard();
        helper.assertTrue(angry && still, "it goes after players, also after loading");
        helper.assertTrue(bite > 4.0F && bite <= 4.6F, "it hits as hard as it is big, but for the armor: " + bite);

        Villager villager = spawn(level, EntityType.VILLAGER, centre);
        run(villager, 5);
        EntityUtils.makeTainted(villager);
        run(villager, 50);
        helper.assertTrue(attacks(villager) && villager.getBrain().getRunningBehaviors().isEmpty(), "a villager forgets what it did");
        villager.discard();
        EntityCultistLeader leader = cultist(helper, ModEntities.CULTIST_LEADER.get(), centre);
        EntityUtils.makeTainted(leader);
        String name = leader.getName().getString();
        helper.assertTrue(name.startsWith("Praetor ") && name.endsWith(" the Tainted"), "name of a boss: " + name);
        leader.discard();
        helper.succeed();
    }

    private static void grapple(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        Cow cow = spawn(level, EntityType.COW, centre);
        cow.setNoAi(true);
        level.setBlockAndUpdate(centre.east(4), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(centre.east(4).above(), Blocks.STONE.defaultBlockState());
        EntityGrapple grapple = new EntityGrapple(level, cow, InteractionHand.MAIN_HAND);
        grapple.shoot(1.0, 0.0, 0.0, 1.5F, 0.0F);
        level.addFreshEntity(grapple);
        cow.setDeltaMovement(Vec3.ZERO);
        cow.fallDistance = 5.0;
        run(grapple, 1);
        helper.assertTrue(EntityGrapple.isOut(cow) && !grapple.isPulling() && cow.getDeltaMovement().equals(Vec3.ZERO), "it flies");
        for (int i = 0; i < 10 && !grapple.isPulling(); i++) {
            run(grapple, 1);
        }
        assertClose(helper, grapple.getX(), centre.getX() + 4, "it sticks to the wall");
        Vec3 way = grapple.position().subtract(cow.position());
        way = way.scale(1.0 / (way.length() * (8.0 - way.length()) * 5.0));
        Vec3 pulled = cow.getDeltaMovement();
        assertClose(helper, pulled.x, way.x, "pull");
        assertClose(helper, pulled.y, way.y + 0.433, "and a jump");
        assertClose(helper, cow.fallDistance, 0.0, "no fall");
        run(grapple, 1);
        assertClose(helper, cow.getDeltaMovement().y - pulled.y, way.y + 0.033, "one jump only");
        cow.setPos(cow.position().add(0.0, 20.0, 0.0));
        cow.setDeltaMovement(Vec3.ZERO);
        run(grapple, 1);
        assertClose(helper, cow.getDeltaMovement().subtract(0.0, 0.033, 0.0).length(), 0.2, "from afar");

        EntityGrapple other = new EntityGrapple(level, cow, InteractionHand.OFF_HAND);
        other.setNoGravity(true);
        level.addFreshEntity(other);
        run(other, 1);
        helper.assertTrue(grapple.isRemoved() && other.isAlive() && EntityGrapple.isOut(cow), "only the last one stays");
        run(other, 28);
        helper.assertTrue(other.isAlive(), "a second and a half");
        run(other, 2);
        helper.assertTrue(other.isRemoved() && !EntityGrapple.isOut(cow), "it hit nothing");

        cow.setPos(Vec3.atBottomCenterOf(centre));
        EntityGrapple last = new EntityGrapple(level, cow, InteractionHand.MAIN_HAND);
        last.shoot(1.0, 0.0, 0.0, 1.5F, 0.0F);
        level.addFreshEntity(last);
        run(last, 5);
        helper.assertTrue(last.isPulling() && last.isAlive(), "again");
        cow.setShiftKeyDown(true);
        run(last, 1);
        helper.assertTrue(last.isRemoved() && !EntityGrapple.isOut(cow), "whoever crouches lets go");
        fluidFloor(helper);
        helper.succeed();
    }

    private static void grappleGun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ItemStack gun = new ItemStack(ModItems.GRAPPLE_GUN.get());
        ServerPlayer player = digger(helper, centre, gun);
        player.setYRot(0.0F); // whatever is alive starts turned a little
        player.setXRot(0.0F);
        AABB around = new AABB(centre).inflate(6.0);
        gun.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(level.getEntitiesOfClass(EntityGrapple.class, around).isEmpty() && !gun.has(ModDataComponents.LOADED), "nothing without vis");

        RechargeHelper.rechargeItemBlindly(gun, player, 100);
        gun.use(level, player, InteractionHand.MAIN_HAND);
        List<EntityGrapple> out = level.getEntitiesOfClass(EntityGrapple.class, around);
        helper.assertTrue(out.size() == 1 && gun.has(ModDataComponents.LOADED) && RechargeHelper.getCharge(gun) == 99, "one vis for each shot");
        EntityGrapple grapple = out.getFirst();
        assertClose(helper, grapple.getX(), player.getX() - 0.2, "beside the head");
        assertClose(helper, grapple.getY(), player.getEyeY() - 0.1, "height");
        helper.assertTrue(Math.abs(grapple.getDeltaMovement().length() - 1.5) < 0.01, "speed");
        run(grapple, 1);
        gun.inventoryTick(level, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(gun.has(ModDataComponents.LOADED), "the globe is out");
        player.setShiftKeyDown(true);
        for (int i = 0; i < 40 && grapple.isAlive(); i++) {
            run(grapple, 1);
        }
        gun.inventoryTick(level, player, EquipmentSlot.MAINHAND);
        helper.assertFalse(gun.has(ModDataComponents.LOADED), "and back");

        Cow cow = spawn(level, EntityType.COW, centre.east(2));
        cow.setNoAi(true);
        EntityGolemDart dart = new EntityGolemDart(level, player);
        dart.setPos(cow.getX() - 1.5, cow.getY(0.5), cow.getZ());
        dart.shoot(1.0, 0.0, 0.0, 1.6F, 0.0F);
        level.addFreshEntity(dart);
        run(dart, 2);
        helper.assertTrue(cow.getHealth() < cow.getMaxHealth() && dart.isRemoved(), "a dart hurts like an arrow");
        helper.assertTrue(dart.getType().builtInRegistryHolder().is(EntityTypeTags.ARROWS), "it is one");
        cow.discard();
        helper.succeed();
    }

    private static GolemProperties golemOf(int material, int head, int arms, int legs, int addon) {
        GolemProperties golem = new GolemProperties();
        golem.setMaterial(GolemMaterial.getMaterials().get(material));
        golem.setHead(GolemHead.getHeads().get(head));
        golem.setArms(GolemArm.getArms().get(arms));
        golem.setLegs(GolemLeg.getLegs().get(legs));
        golem.setAddon(GolemAddon.getAddons().get(addon));
        return golem;
    }

    private static EntityThaumcraftGolem golem(GameTestHelper helper, ServerPlayer owner, BlockPos pos, GolemProperties properties) {
        ServerLevel level = helper.getLevel();
        EntityThaumcraftGolem golem = new EntityThaumcraftGolem(ModEntities.GOLEM.get(), level);
        golem.setPos(Vec3.atBottomCenterOf(pos));
        golem.setOwner(owner);
        golem.setValidSpawn();
        golem.setProperties(properties);
        golem.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
        level.addFreshEntity(golem);
        return golem;
    }

    private static void golemParts(GameTestHelper helper) {
        GolemProperties plain = golemOf(0, 0, 0, 0, 0);
        helper.assertValueEqual(plain.toLong(), 0L, "nothing but the first of each");
        helper.assertValueEqual(plain.getTraits(), Set.of(EnumGolemTrait.LIGHT), "wood");
        helper.assertValueEqual(plain.generateComponents().stream().map(ItemStack::toString).toList(), List.of("3 thaumcraft:plank_greatwood",
                "2 thaumcraft:mechanism_simple", "1 thaumcraft:mind_clockwork"), "what it takes");
        GolemProperties dear = golemOf(5, 2, 4, 3, 1);
        dear.setRank(7);
        GolemProperties copy = GolemProperties.fromLong(dear.toLong());
        helper.assertTrue(copy.getMaterial().key.equals("VOID") && copy.getHead().key.equals("SMART_ARMORED") && copy.getArms().key.equals("DARTS")
                && copy.getLegs().key.equals("FLYER") && copy.getAddon().key.equals("ARMORED") && copy.getRank() == 7, "a long remembers all");
        helper.assertValueEqual(copy.getTraits(), Set.of(EnumGolemTrait.REPAIR, EnumGolemTrait.SMART, EnumGolemTrait.FIGHTER, EnumGolemTrait.CLUMSY,
                EnumGolemTrait.RANGED, EnumGolemTrait.FLYER, EnumGolemTrait.HEAVY), "armor makes up for both weak parts");
        helper.assertValueEqual(golemOf(0, 0, 0, 0, 1).getTraits(), Set.of(EnumGolemTrait.ARMORED), "heavy armor on light wood");
        helper.assertTrue(GolemProperties.fromLong(-1L).getMaterial() != null, "no such part");

        List<GolemPart<?>> parts = new ArrayList<>(GolemHead.getHeads());
        parts.addAll(GolemArm.getArms());
        parts.addAll(GolemLeg.getLegs());
        parts.addAll(GolemAddon.getAddons());
        helper.assertValueEqual(parts.size(), 18, "parts");
        for (GolemPart<?> part : parts) {
            part.components.forEach(component -> helper.assertFalse(component.apply(plain.getMaterial()).isEmpty(), "made of nothing: " + part.key));
            if (part.model != null) {
                hasAsset(helper, part.model.objModel());
                if (part.model.texture() != null) {
                    hasAsset(helper, part.model.texture());
                }
            }
        }
        GolemMaterial.getMaterials().forEach(material -> hasAsset(helper, material.texture));
        helper.succeed();
    }

    private static void hasAsset(GameTestHelper helper, Identifier file) {
        helper.assertTrue(ModGameTests.class.getResource("/assets/" + file.getNamespace() + "/" + file.getPath()) != null, "no " + file);
    }

    private static void golemOrders(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        ItemStack placer = ItemGolemPlacer.make(golemOf(1, 1, 0, 0, 3));
        placer.set(ModDataComponents.GOLEM_XP.get(), 123);
        ServerPlayer owner = digger(helper, centre.west(3), placer);
        AABB around = new AABB(centre).inflate(5.0);
        placer.onItemUseFirst(new UseOnContext(owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(centre.below()), Direction.UP, centre.below(), false)));
        List<EntityThaumcraftGolem> golems = level.getEntitiesOfClass(EntityThaumcraftGolem.class, around);
        helper.assertTrue(golems.size() == 1 && placer.isEmpty(), "one golem out of one item");
        EntityThaumcraftGolem golem = golems.getFirst();
        run(golem, 1);
        helper.assertTrue(golem.isAlive() && golem.isOwner(owner) && golem.rankXp == 123 && golem.getHomePosition().equals(centre), "it knows whose it is");
        assertClose(helper, golem.getMaxHealth(), 22.0, "iron, but fragile");
        helper.assertValueEqual(golem.getArmorValue(), 6, "armor");
        assertClose(helper, golem.getHealth(), 10.0, "it starts weak");
        run(golem, 100);
        assertClose(helper, golem.getHealth(), 11.0, "and mends itself");
        run(golem, 1);

        golem.holdItem(new ItemStack(Items.STICK, 60));
        helper.assertValueEqual(golem.canCarryAmount(new ItemStack(Items.STICK)), 4 + 64, "two stacks for a hauler");
        ItemStack rest = golem.holdItem(new ItemStack(Items.STICK, 10));
        helper.assertTrue(rest.isEmpty() && golem.getMainHandItem().getCount() == 64 && golem.getOffhandItem().getCount() == 6, "both hands");
        helper.assertTrue(golem.holdItem(new ItemStack(Items.STONE, 2)).getCount() == 2 && !golem.canCarry(new ItemStack(Items.STONE), true), "full");
        helper.assertTrue(golem.canCarry(new ItemStack(Items.STICK, 60), true) && !golem.canCarry(new ItemStack(Items.STICK, 60), false), "a part of it");
        helper.assertValueEqual(golem.dropItem(new ItemStack(Items.STICK, 64)).getCount(), 64, "one hand");
        helper.assertTrue(golem.getMainHandItem().getCount() == 6 && golem.getOffhandItem().isEmpty(), "the other hand gives");

        ServerPlayer stranger = digger(helper, centre.west(3), new ItemStack(Items.RED_DYE));
        golem.interact(stranger, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertValueEqual((int) golem.getGolemColor(), 0, "not his");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE));
        golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(golem.getGolemColor() == DyeColor.RED.getId() + 1 && owner.getMainHandItem().isEmpty(), "a red flag");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GOLEM_BELL.get()));
        golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(golem.isFollowingOwner() && !golem.hasHome(), "it follows");
        TagValueOutput away = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        golem.saveWithoutId(away);
        EntityThaumcraftGolem back = new EntityThaumcraftGolem(ModEntities.GOLEM.get(), level);
        back.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), away.buildResult()));
        helper.assertTrue(back.isFollowingOwner() && !back.hasHome(), "and still does after loading");
        golem.setPos(golem.position().add(2.0, 0.0, 0.0));
        golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(!golem.isFollowingOwner() && golem.getHomePosition().equals(centre.east(2)), "it stays here");

        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        golem.saveWithoutId(saved);
        EntityThaumcraftGolem loaded = new EntityThaumcraftGolem(ModEntities.GOLEM.get(), level);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(loaded.getProperties().toLong() == golem.getProperties().toLong() && loaded.getGolemColor() == golem.getGolemColor()
                && loaded.rankXp == 123 && loaded.getHomePosition().equals(centre.east(2)) && loaded.isOwned(), "saved");
        assertClose(helper, loaded.getHealth(), golem.getHealth(), "with its health");

        owner.setShiftKeyDown(true);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
        golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(golem.isAlive(), "a tag is not an order");
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        List<ItemStack> dropped = level.getEntitiesOfClass(ItemEntity.class, around).stream().map(ItemEntity::getItem).toList();
        helper.assertTrue(golem.isRemoved() && dropped.stream().anyMatch(stack -> stack.is(Items.STICK) && stack.getCount() == 6), "it lets go of all");
        helper.assertTrue(dropped.stream().anyMatch(stack -> stack.is(ModItems.GOLEM.get()) && stack.getOrDefault(ModDataComponents.GOLEM_XP.get(), 0) == 123
                && stack.getOrDefault(ModDataComponents.GOLEM_PROPS.get(), 0L) == golem.getProperties().toLong()), "and into the pocket");
        EntityThaumcraftGolem nobodys = spawn(level, ModEntities.GOLEM.get(), centre);
        run(nobodys, 1);
        helper.assertTrue(nobodys.isRemoved(), "nobody placed it");
        clearItems(helper);
        helper.succeed();
    }

    private static void golemFights(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer owner = player(helper);
        EntityThaumcraftGolem brute = golem(helper, owner, centre, golemOf(4, 0, 2, 0, 0));
        assertClose(helper, brute.getAttributeValue(Attributes.ATTACK_DAMAGE), 6.0, "thaumium claws");
        float health = brute.getHealth();
        brute.hurtServer(level, level.damageSources().lava(), 4.0F);
        brute.invulnerableTime = 0;
        brute.hurtServer(level, level.damageSources().cactus(), 4.0F);
        assertClose(helper, brute.getHealth(), health, "neither fire nor thorns");
        brute.setHealth(brute.getMaxHealth());
        brute.invulnerableTime = 0;
        brute.hurtServer(level, level.damageSources().explosion(null, null), 1000.0F);
        helper.assertTrue(brute.isAlive() && brute.getHealth() < brute.getMaxHealth(), "nor a blast");
        brute.causeFallDamage(10.0, 1.0F, level.damageSources().fall());
        helper.assertTrue(brute.getHealth() < brute.getMaxHealth() / 2.0F + 5.0F, "but a fall");
        brute.discard();

        EntityThaumcraftGolem deft = golem(helper, owner, centre, golemOf(1, 1, 1, 0, 2));
        assertClose(helper, deft.getAttributeValue(Attributes.ATTACK_DAMAGE), 3.0, "iron hands");
        Husk husk = spawn(level, EntityType.HUSK, centre.east());
        husk.setHealth(1.0F);
        AABB around = new AABB(centre).inflate(5.0);
        level.getEntitiesOfClass(ExperienceOrb.class, around).forEach(Entity::discard);
        helper.assertTrue(deft.doHurtTarget(level, husk) && !husk.isAlive(), "a kill");
        helper.assertFalse(level.getEntitiesOfClass(ExperienceOrb.class, around).isEmpty(), "as if by a player");
        helper.assertValueEqual(deft.rankXp, 8, "it learns");
        deft.addRankXp(1000);
        helper.assertTrue(deft.getProperties().getRank() == 1 && deft.rankXp == 8, "a rank");
        husk = spawn(level, EntityType.HUSK, centre.east(4));
        husk.setNoAi(true);
        deft.setTarget(husk);
        deft.setDeltaMovement(0.0, -0.1, 0.0); // the first look for a way is the only one while the world stands still
        deft.setOnGround(true);
        for (int i = 0; i < 200 && husk.getHealth() == husk.getMaxHealth(); i++) {
            run(deft, 1);
        }
        helper.assertTrue(deft.isInCombat() && husk.getHealth() < husk.getMaxHealth(), "it goes for him");
        deft.setTarget(owner);
        run(deft, 1);
        helper.assertTrue(deft.getTarget() == null && !deft.isInCombat(), "not for its owner");
        deft.discard();

        EntityThaumcraftGolem archer = golem(helper, owner, centre.west(6), golemOf(0, 0, 4, 0, 0));
        husk.setHealth(20.0F);
        husk.setPos(Vec3.atBottomCenterOf(centre.east(5)));
        archer.setTarget(husk);
        around = around.inflate(4.0);
        for (int i = 0; i < 80 && level.getEntitiesOfClass(EntityGolemDart.class, around).isEmpty(); i++) {
            run(archer, 1);
        }
        helper.assertFalse(level.getEntitiesOfClass(EntityGolemDart.class, around).isEmpty(), "darts");
        helper.assertTrue(archer.distanceToSqr(husk) > 4.0, "from afar");
        level.getEntitiesOfClass(EntityGolemDart.class, around).forEach(Entity::discard);
        archer.discard();
        husk.discard();
        helper.succeed();
    }

    private static void golemWalks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer owner = player(helper);
        for (int legs = 0; legs < 4; legs++) {
            EntityThaumcraftGolem golem = golem(helper, owner, centre.west(4), golemOf(0, 0, 0, legs, 0));
            run(golem, 1);
            golem.setPos(Vec3.atBottomCenterOf(centre.east(4)));
            int ticks = 0;
            while (ticks < 600 && golem.getHomePosition().distToCenterSqr(golem.position()) > 5.0) {
                run(golem, 1);
                ticks++;
            }
            helper.assertTrue(ticks < 600, "it did not come home on legs " + legs + ": " + golem.position().subtract(Vec3.atBottomCenterOf(centre)));
            if (legs == 3) {
                helper.assertTrue(golem.isNoGravity(), "it flies");
            }
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GOLEM_BELL.get()));
            owner.setPos(Vec3.atBottomCenterOf(centre.east(5)));
            golem.setPos(Vec3.atBottomCenterOf(centre.west(7)));
            golem.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
            for (ticks = 0; ticks < 600 && golem.distanceToSqr(owner) > 9.0; ticks++) {
                run(golem, 1);
            }
            helper.assertTrue(golem.distanceToSqr(owner) <= 9.0, "it did not follow on legs " + legs + ": " + golem.position().subtract(owner.position()));
            if (legs == 0) { // hanging in the air it finds no way
                golem.getNavigation().stop();
                golem.setNoGravity(true);
                golem.setOnGround(false);
                golem.setDeltaMovement(Vec3.ZERO);
                golem.setPos(Vec3.atBottomCenterOf(centre.offset(-7, 3, 0)));
                run(golem, 10);
                helper.assertTrue(golem.distanceToSqr(owner) <= 9.0, "whoever is left behind turns up: " + golem.position().subtract(owner.position()));
            }
            golem.discard();
        }
        EntityThaumcraftGolem climber = golem(helper, owner, centre, golemOf(0, 0, 0, 2, 0));
        helper.assertFalse(climber.causeFallDamage(20.0, 1.0F, level.damageSources().fall()), "climbers land softly");
        climber.holdItem(new ItemStack(Items.STICK, 5));
        clearItems(helper);
        climber.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(5.0)).stream()
                .anyMatch(item -> item.getItem().is(Items.STICK) && item.getItem().getCount() == 5), "it drops what it carried");
        climber.discard();
        clearItems(helper);
        helper.succeed();
    }

    /** Puts a seal there and lets nobody's settings stay on it. */
    private static SealEntity seal(GameTestHelper helper, BlockPos pos, Direction side, String kind, ServerPlayer owner) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(SealHandler.addSealEntity(level, pos, side, SealHandler.createSeal("thaumcraft:" + kind), owner), kind + " is placed");
        return SealHandler.getSealEntity(level, new SealPos(pos, side));
    }

    /** Lets the golem work until something is done. */
    private static void work(GameTestHelper helper, EntityThaumcraftGolem golem, String what, BooleanSupplier done, SealEntity... seals) {
        for (int i = 0; i < 1500 && !done.getAsBoolean(); i++) {
            for (SealEntity seal : seals) {
                seal.tickSealEntity(helper.getLevel());
            }
            run(golem, 1);
        }
        helper.assertTrue(done.getAsBoolean(), what + ", but it is at " + golem.position() + " with " + golem.getCarrying() + " and " + golem.getTask());
    }

    private static void removeSeals(GameTestHelper helper, SealEntity... seals) {
        for (SealEntity seal : seals) {
            SealHandler.removeSealEntity(helper.getLevel(), seal.getSealPos(), true);
        }
    }

    private static Container chest(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
        helper.getLevel().setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        Container chest = (Container) helper.getLevel().getBlockEntity(pos);
        for (int i = 0; i < stacks.length; i++) {
            chest.setItem(i, stacks[i]);
        }
        return chest;
    }

    private static void sealsMoveItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        ServerPlayer owner = player(helper);
        Container store = chest(helper, centre.west(4));
        SealEntity collect = seal(helper, centre.east(3).below(), Direction.UP, "pickup", owner);
        SealEntity fill = seal(helper, centre.west(4), Direction.UP, "fill", owner);
        EntityThaumcraftGolem golem = golem(helper, owner, centre, golemOf(0, 0, 0, 0, 0));
        ItemEntity item = new ItemEntity(level, centre.getX() + 4.5, centre.getY(), centre.getZ() + 0.5, new ItemStack(Items.STICK, 10));
        item.setOnGround(true);
        level.addFreshEntity(item);
        work(helper, golem, "it picks up", () -> item.isRemoved() && golem.isCarrying(new ItemStack(Items.STICK)), collect);
        work(helper, golem, "it stores", () -> store.countItem(Items.STICK) == 10 && golem.getCarrying().getFirst().isEmpty(), fill);
        removeSeals(helper, collect, fill);

        SealEntity empty = seal(helper, centre.west(4), Direction.EAST, "empty", owner);
        ISealConfigFilter filter = (ISealConfigFilter) empty.getSeal();
        filter.setBlacklist(false);
        filter.setFilterSlot(0, new ItemStack(Items.APPLE));
        store.setItem(5, new ItemStack(Items.APPLE, 3));
        Container other = chest(helper, centre.east(4));
        SealEntity otherFill = seal(helper, centre.east(4), Direction.WEST, "fill", owner);
        otherFill.setColor((byte) (DyeColor.RED.getId() + 1));
        golem.setGolemColor((byte) (DyeColor.BLUE.getId() + 1));
        work(helper, golem, "it takes only the apples", () -> golem.isCarrying(new ItemStack(Items.APPLE)), empty);
        helper.assertTrue(store.countItem(Items.APPLE) == 0 && store.countItem(Items.STICK) == 10, "the filter holds");
        for (int i = 0; i < 100; i++) {
            otherFill.tickSealEntity(level);
            run(golem, 1);
        }
        helper.assertTrue(other.isEmpty(), "a red seal is not for a blue golem");
        otherFill.setColor((byte) 0);
        work(helper, golem, "one without a colour is", () -> other.countItem(Items.APPLE) == 3, otherFill);
        removeSeals(helper, empty, otherFill);

        // the stock asks and the provider gives
        SealEntity provider = seal(helper, centre.west(4), Direction.EAST, "provider", owner);
        SealEntity stock = seal(helper, centre.east(4), Direction.WEST, "stock", owner);
        ((ISealConfigFilter) stock.getSeal()).setFilterSlot(0, new ItemStack(Items.STICK));
        ((ISealConfigFilter) stock.getSeal()).setFilterSlotSize(0, 6);
        work(helper, golem, "it brings what is asked for", () -> other.countItem(Items.STICK) >= 6, provider, stock);
        for (int i = 0; i < 100; i++) {
            provider.tickSealEntity(level);
            stock.tickSealEntity(level);
            run(golem, 1);
        }
        helper.assertTrue(other.countItem(Items.STICK) == 6 && store.countItem(Items.STICK) == 4, "and no more than that");
        removeSeals(helper, provider, stock);
        golem.discard();
        clearItems(helper);
        helper.succeed();
    }

    private static void sealsBreakAndHarvest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        ServerPlayer owner = player(helper);
        AABB around = new AABB(centre).inflate(8.0);
        SealEntity breaker = seal(helper, centre.east(3).below(), Direction.UP, "breaker", owner);
        ((ISealConfigFilter) breaker.getSeal()).setBlacklist(false);
        ((ISealConfigFilter) breaker.getSeal()).setFilterSlot(0, new ItemStack(Blocks.IRON_ORE));
        BlockPos ore = centre.offset(4, 0, 1);
        BlockPos dirt = centre.offset(4, 0, -1);
        level.setBlock(ore, Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(dirt, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        EntityThaumcraftGolem miner = golem(helper, owner, centre, golemOf(0, 1, 3, 0, 0));
        work(helper, miner, "it breaks the ore", () -> level.isEmptyBlock(ore), breaker);
        helper.assertTrue(level.getBlockState(dirt).is(Blocks.DIRT), "and nothing else");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, around).stream().anyMatch(item -> item.getItem().is(Items.RAW_IRON)), "the ore drops something");
        level.removeBlock(dirt, false);
        removeSeals(helper, breaker);

        SealEntity lumber = seal(helper, centre.east(3).below(), Direction.UP, "lumber", owner);
        List<BlockPos> trunk = List.of(ore, ore.above(), ore.above(2));
        trunk.forEach(pos -> level.setBlock(pos, Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS));
        work(helper, miner, "it fells the tree", () -> trunk.stream().allMatch(level::isEmptyBlock), lumber);
        removeSeals(helper, lumber);
        miner.discard();
        clearItems(helper);

        SealEntity harvest = seal(helper, centre.east(3).below(), Direction.UP, "harvest", owner);
        // not wheat: the light does not get here within the one tick of the test
        level.setBlock(ore.below(), Blocks.SOUL_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(ore, Blocks.NETHER_WART.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3), Block.UPDATE_CLIENTS);
        EntityThaumcraftGolem farmer = golem(helper, owner, centre, golemOf(0, 1, 1, 0, 0));
        work(helper, farmer, "it harvests", () -> level.isEmptyBlock(ore), harvest);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, around).stream().anyMatch(item -> item.getItem().is(Items.NETHER_WART)), "what has grown");
        farmer.holdItem(new ItemStack(Items.NETHER_WART, 2));
        work(helper, farmer, "it plants again", () -> level.getBlockState(ore).is(Blocks.NETHER_WART), harvest);
        helper.assertTrue(farmer.getCarrying().getFirst().getCount() == 1, "with a seed of its own");
        removeSeals(helper, harvest);

        BlockPos lever = centre.west(3);
        level.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), Block.UPDATE_CLIENTS);
        SealEntity use = seal(helper, lever, Direction.UP, "use", owner);
        ((ISealConfigToggles) use.getSeal()).setToggle(6, true);
        work(helper, farmer, "it pulls the lever", () -> level.getBlockState(lever).getValue(BlockStateProperties.POWERED), use);
        removeSeals(helper, use);
        farmer.discard();
        level.removeBlock(lever, false);
        level.removeBlock(ore, false);
        clearItems(helper);
        helper.succeed();
    }

    private static void sealsFight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer owner = player(helper);
        SealEntity guard = seal(helper, centre.east(3).below(), Direction.UP, "guard", owner);
        EntityThaumcraftGolem fighter = golem(helper, owner, centre, golemOf(4, 1, 2, 0, 0));
        Husk husk = spawn(level, EntityType.HUSK, centre.east(4));
        husk.setNoAi(true);
        Cow cow = spawn(level, EntityType.COW, centre.offset(3, 0, 2));
        cow.setNoAi(true);
        // the blows are for golem_fights: while the world stands still it looks for a way to its target only once
        work(helper, fighter, "it guards", () -> fighter.getTarget() == husk, guard);
        husk.discard();
        fighter.setTarget(null);
        for (int i = 0; i < 100; i++) {
            guard.tickSealEntity(level);
            run(fighter, 1);
        }
        helper.assertTrue(fighter.getTarget() == null, "animals are left alone");
        removeSeals(helper, guard);

        SealEntity butcher = seal(helper, centre.east(3).below(), Direction.UP, "butcher", owner);
        List<Cow> herd = Stream.of(cow, spawn(level, EntityType.COW, centre.offset(4, 0, 0)), spawn(level, EntityType.COW, centre.offset(4, 0, -1))).toList();
        herd.forEach(animal -> animal.setNoAi(true));
        work(helper, fighter, "it goes for one of three", () -> herd.contains(fighter.getTarget()), butcher);
        fighter.getTarget().discard();
        fighter.setTarget(null);
        for (int i = 0; i < 450; i++) {
            butcher.tickSealEntity(level);
            run(fighter, 1);
        }
        helper.assertTrue(fighter.getTarget() == null, "and leaves two");
        removeSeals(helper, butcher);
        herd.forEach(Entity::discard);
        fighter.discard();
        clearItems(helper);
        helper.succeed();
    }

    private static void sealSettings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        BlockPos floor = centre.below();
        ItemStack placer = ItemSealPlacer.getSealStack("thaumcraft:pickup_advanced").copyWithCount(2);
        ServerPlayer owner = digger(helper, centre.west(2), placer);
        UseOnContext onFloor = new UseOnContext(owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false));
        placer.onItemUseFirst(onFloor);
        placer.onItemUseFirst(onFloor);
        SealEntity seal = SealHandler.getSealEntity(level, new SealPos(floor, Direction.UP));
        helper.assertTrue(seal != null && placer.getCount() == 1, "one seal for one side");
        helper.assertTrue(seal.getArea().equals(new BlockPos(3, 1, 3)) && GolemHelper.getBoundsForArea(seal).equals(new AABB(centre).inflate(2.0, 0.0, 2.0)), "its area");

        SealBaseContainer menu = new SealBaseContainer(1, owner.getInventory(), seal);
        ISealConfigFilter filter = (ISealConfigFilter) seal.getSeal();
        helper.assertTrue(menu.slots.size() == 9 + 36 && menu.category == ISealGui.CAT_AREA && !menu.slots.getFirst().isActive(), "it opens with the area");
        menu.setCarried(new ItemStack(Items.STICK, 5));
        menu.clicked(0, 0, ContainerInput.PICKUP, owner);
        helper.assertTrue(filter.getFilterSlot(0).isEmpty(), "slots of another category do nothing");
        for (int button : new int[] {SealBaseContainer.AREA_X + 1, SealBaseContainer.AREA_Y, SealBaseContainer.AREA_Y + 1, SealBaseContainer.AREA_Z}) {
            menu.clickMenuButton(owner, button);
        }
        helper.assertValueEqual(seal.getArea(), new BlockPos(4, 2, 2), "area");
        menu.clickMenuButton(owner, 1);
        menu.clicked(0, 0, ContainerInput.PICKUP, owner);
        helper.assertTrue(filter.getFilterSlot(0).is(Items.STICK) && filter.getFilterSlot(0).getCount() == 1 && menu.getCarried().getCount() == 5, "a picture of the item");
        menu.clickMenuButton(owner, SealBaseContainer.WHITELIST);
        menu.clickMenuButton(owner, 2);
        menu.clickMenuButton(owner, SealBaseContainer.TOGGLE_ON + 2);
        menu.clickMenuButton(owner, 3);
        for (int i = 0; i < 9; i++) {
            menu.clickMenuButton(owner, SealBaseContainer.PRIORITY + 1);
        }
        menu.clickMenuButton(owner, SealBaseContainer.COLOR + 1);
        menu.clickMenuButton(owner, SealBaseContainer.LOCK);
        ServerPlayer stranger = player(helper);
        menu.clickMenuButton(stranger, SealBaseContainer.UNLOCK);
        helper.assertTrue(seal.isLocked() && seal.getPriority() == 5 && seal.getColor() == 1, "priority, colour and lock");

        // saved and sent the same way
        SealEntity loaded = SealEntity.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), seal.payload(level.registryAccess()).data().get()));
        ISealConfigFilter loadedFilter = (ISealConfigFilter) loaded.getSeal();
        helper.assertTrue(loaded.getSealPos().equals(seal.getSealPos()) && loaded.getArea().equals(seal.getArea()) && loaded.isLocked() && loaded.getPriority() == 5
                && loaded.getColor() == 1 && loaded.getOwner().equals(owner.getStringUUID()) && !loadedFilter.isBlacklist()
                && loadedFilter.getFilterSlot(0).is(Items.STICK) && ((ISealConfigToggles) loaded.getSeal()).getToggles()[2].value, "it is saved");
        helper.assertTrue(level.getChunkAt(floor).getData(ModAttachments.SEALS).contains(seal), "with its chunk");
        LevelChunk copy = new LevelChunk(level, ChunkPos.containing(floor));
        copy.readAttachmentsFromNBT(level.registryAccess(), level.getChunkAt(floor).writeAttachmentsToNBT(level.registryAccess()));
        helper.assertTrue(copy.getData(ModAttachments.SEALS).stream().anyMatch(saved -> saved.getSealPos().equals(seal.getSealPos()) && saved.isLocked()), "and comes back with it");
        for (EnumGolemTrait trait : EnumGolemTrait.values()) {
            helper.assertTrue(ModGameTests.class.getResource("/assets/thaumcraft/" + trait.icon.getPath()) != null, "no picture of " + trait);
        }

        EntityThaumcraftGolem foreign = golem(helper, stranger, centre, golemOf(0, 1, 0, 0, 0));
        EntityThaumcraftGolem own = golem(helper, owner, centre, golemOf(0, 1, 0, 0, 0));
        EntityThaumcraftGolem simple = golem(helper, owner, centre, golemOf(0, 0, 0, 0, 0));
        helper.assertTrue(own.isValidFor(seal) && !foreign.isValidFor(seal) && !simple.isValidFor(seal), "only for the smart ones of its owner");
        Stream.of(foreign, own, simple).forEach(Entity::discard);

        // the redstone, and the bell
        menu.clickMenuButton(owner, SealBaseContainer.REDSTONE_ON);
        level.setBlock(floor.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertTrue(seal.isStoppedByRedstone(level), "redstone stops it");
        level.setBlock(floor.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertFalse(seal.isStoppedByRedstone(level), "for as long as it is there");
        ItemStack bell = new ItemStack(ModItems.GOLEM_BELL.get());
        owner.setItemInHand(InteractionHand.MAIN_HAND, bell);
        owner.setShiftKeyDown(true);
        bell.onItemUseFirst(onFloor);
        helper.assertTrue(SealHandler.getSealEntity(level, seal.getSealPos()) == null && !menu.stillValid(owner)
                && !level.getChunkAt(floor).getData(ModAttachments.SEALS).contains(seal), "the bell takes it off");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(3.0)).stream()
                .anyMatch(item -> ItemStack.isSameItem(item.getItem(), placer)), "and gives it back");

        List<ItemStack> wool = List.of(new ItemStack(Items.RED_WOOL), new ItemStack(Items.BLUE_WOOL), new ItemStack(Items.STONE));
        helper.assertTrue(InventoryUtils.areItemStacksEqual(wool.get(0), wool.get(1), new InvFilter(true, false, false, false))
                && !InventoryUtils.areItemStacksEqual(wool.get(0), wool.get(1), InvFilter.STRICT)
                && !InventoryUtils.areItemStacksEqual(wool.get(0), wool.get(2), new InvFilter(true, true, false, false)), "wool was one item in 1.12");
        clearItems(helper);
        helper.succeed();
    }

    /** A golem press in each direction, out of a full cauldron and a worn anvil. */
    private static void golemPressBuild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        DustTriggerMultiblock trigger = ModDustTriggers.BLUEPRINTS.get(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "golempress"));
        BlockPos base = helper.absolutePos(TABLE.above(4));
        BlockState piston = Blocks.PISTON.defaultBlockState();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos at = base.relative(facing, 4);
            level.setBlockAndUpdate(at.relative(facing.getOpposite()), Blocks.WATER_CAULDRON.defaultBlockState());
            level.setBlockAndUpdate(at.relative(facing.getClockWise()), ModBlocks.TABLE_STONE.get().defaultBlockState());
            BlockPos corner = at.relative(facing.getOpposite()).relative(facing.getClockWise());
            level.setBlockAndUpdate(corner.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(corner, Blocks.CHIPPED_ANVIL.defaultBlockState());
            level.setBlockAndUpdate(at.above(), Blocks.IRON_BARS.defaultBlockState());
            level.setBlockAndUpdate(at, piston);
            helper.assertTrue(trigger.getValidFace(level, player, at, Direction.UP) == null, "the piston has to look up");
            level.setBlockAndUpdate(at, piston.setValue(BlockStateProperties.FACING, Direction.UP));
            IDustTrigger.Placement placement = trigger.getValidFace(level, player, at, Direction.UP);
            helper.assertTrue(placement != null, "found facing " + facing);
            helper.assertTrue(trigger.getValidFace(level, novice(helper), at, Direction.UP) == null, "only with research");
            trigger.execute(level, player, at, placement, Direction.UP);
        }
        helper.startSequence().thenWaitUntil(() -> {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                BlockPos at = base.relative(facing, 4);
                BlockState press = level.getBlockState(at);
                helper.assertTrue(press.is(ModBlocks.GOLEM_BUILDER.get()), "a press at " + facing);
                helper.assertValueEqual(press.getValue(BlockGolemBuilder.FACING), facing, "facing");
                helper.assertTrue(level.getBlockState(at.above()).is(ModBlocks.PLACEHOLDER_BARS.get()), "bars");
                helper.assertTrue(level.getBlockState(at.relative(facing.getOpposite())).is(ModBlocks.PLACEHOLDER_CAULDRON.get()), "cauldron");
                helper.assertTrue(level.getBlockState(at.relative(facing.getClockWise())).is(ModBlocks.PLACEHOLDER_TABLE.get()), "table");
                helper.assertTrue(level.getBlockState(at.relative(facing.getOpposite()).relative(facing.getClockWise()))
                        .is(ModBlocks.PLACEHOLDER_ANVIL.get()), "anvil");
            }
        }).thenExecute(() -> {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                BlockPos at = base.relative(facing, 4);
                BlockPos corner = at.relative(facing.getOpposite()).relative(facing.getClockWise());
                boolean itself = facing == Direction.NORTH;
                level.removeBlock(itself ? at : at.above(), false);
                BlockState middle = level.getBlockState(at);
                helper.assertTrue(itself ? middle.isAir() : middle == piston.setValue(BlockStateProperties.FACING, Direction.UP), "a piston");
                helper.assertTrue(level.getBlockState(at.above()).is(itself ? Blocks.IRON_BARS : Blocks.AIR), "bars again");
                helper.assertTrue(level.getBlockState(corner).is(Blocks.ANVIL), "a new anvil");
                helper.assertTrue(level.getBlockState(at.relative(facing.getOpposite())).is(Blocks.CAULDRON), "an empty cauldron");
                helper.assertTrue(level.getBlockState(at.relative(facing.getClockWise())).is(ModBlocks.TABLE_STONE.get()), "a table");
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }).thenSucceed();
    }

    /** From an order in the window to the finished golem, with components of a chest and of the player. */
    private static void golemPressWork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.MECHANISM, 100);
        BlockPos pos = helper.absolutePos(TABLE.above());
        TileGolemBuilder press = device(helper, TABLE.above(), ModBlocks.GOLEM_BUILDER.get(), Direction.UP, TileGolemBuilder.class);
        ServerPlayer player = player(helper);
        GolemProperties golem = golemOf(1, 0, 1, 0, 0);
        List<ItemStack> parts = golem.generateComponents();
        int cost = golem.getTraits().size() * 2 + parts.stream().mapToInt(ItemStack::getCount).sum();
        Runnable stock = () -> {
            Container chest = chest(helper, pos.west(), parts.getFirst().copy());
            helper.assertTrue(chest.countItem(parts.getFirst().getItem()) > 0, "stocked");
            player.getInventory().clearContent();
            parts.stream().skip(1).forEach(part -> player.getInventory().add(part.copy()));
        };
        Consumer<Integer> work = ticks -> {
            for (int i = 0; i < ticks; i++) {
                TileGolemBuilder.serverTick(level, pos, press.getBlockState(), press);
            }
        };
        stock.run();
        ContainerGolemBuilder menu = new ContainerGolemBuilder(1, player.getInventory(), press);
        menu.order(player, golem.toLong(), false);
        helper.assertTrue(menu.isFound(0) && !menu.isFound(1), "the chest has the first one");
        ServerPlayer novice = novice(helper);
        parts.forEach(part -> novice.getInventory().add(part.copy()));
        menu.order(novice, golem.toLong(), true);
        helper.assertValueEqual(press.cost, 0, "unknown parts");

        golem.setRank(5);
        menu.order(player, golem.toLong(), true);
        golem.setRank(0);
        helper.assertValueEqual(press.cost, cost, "cost");
        helper.assertTrue(player.getInventory().isEmpty() && ((Container) level.getBlockEntity(pos.west())).isEmpty(), "the parts are used up");
        helper.assertValueEqual(press.addEssentia(Aspect.FIRE, 1, Direction.NORTH), 0, "no fire");
        helper.assertTrue(press.addEssentia(Aspect.MECHANISM, 2, Direction.NORTH) == 1 && press.addEssentia(Aspect.MECHANISM, 1, Direction.NORTH) == 0,
                "one at a time");
        work.accept(5 * (cost - 1));
        helper.assertTrue(press.cost == 1 && press.isEmpty(), "still at work");
        TileGolemBuilder saved = new TileGolemBuilder(pos, press.getBlockState());
        saved.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), press.saveCustomOnly(level.registryAccess())));
        helper.assertTrue(saved.getSuctionAmount(Direction.DOWN) == 128 && saved.cost == 1 && saved.maxCost == cost, "saved");
        work.accept(5);
        helper.assertTrue(ItemStack.matches(press.getItem(0), ItemGolemPlacer.make(golem)), "a golem without a rank");
        helper.assertValueEqual(jar.getAspects().getAmount(Aspect.MECHANISM), 100 - (cost - 1), "machina from the jar");
        helper.assertTrue(press.getSuctionAmount(Direction.DOWN) == 0 && press.addEssentia(Aspect.MECHANISM, 1, Direction.NORTH) == 0, "done");

        menu.order(player, golem.toLong(), true);
        helper.assertValueEqual(press.cost, 0, "nothing to make it of");
        stock.run();
        menu.order(player, golem.toLong(), true);
        work.accept(5 * cost);
        helper.assertValueEqual(press.getItem(0).getCount(), 2, "on the same pile");
        stock.run();
        menu.order(player, golemOf(0, 0, 0, 0, 0).toLong(), true);
        helper.assertValueEqual(press.cost, 0, "no room for another kind");
        helper.assertFalse(menu.getSlot(0).mayPlace(ItemGolemPlacer.make(golem)), "only taken by hand");
        Stream.of(GolemHead.getHeads(), GolemArm.getArms(), GolemLeg.getLegs(), GolemAddon.getAddons()).flatMap(List::stream)
                .filter(part -> !part.key.equals("NONE")).forEach(part -> helper.assertTrue(
                        ModGameTests.class.getResource("/assets/thaumcraft/" + part.icon.getPath()) != null, "no picture of " + part.icon));
        helper.assertTrue(TheorycraftManager.aids.values().stream().anyMatch(aid -> aid.getAidObject() == ModBlocks.GOLEM_BUILDER.get()), "aid");
        helper.succeed();
    }

    /** What is ordered at the logistics window gets to the chest or to the player, all of it and only once. */
    private static void golemLogistics(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        ServerPlayer owner = player(helper);
        owner.setPos(Vec3.atBottomCenterOf(centre.west(2)));
        Container store = chest(helper, centre.west(5), new ItemStack(Items.STICK, 64), new ItemStack(Items.STICK, 26), new ItemStack(Items.APPLE, 3));
        Container other = chest(helper, centre.east(4));
        SealEntity provider = seal(helper, centre.west(5), Direction.EAST, "provider", owner);
        SealEntity second = seal(helper, centre.west(5), Direction.UP, "provider", owner);
        ItemResource stick = ItemResource.of(Items.STICK);
        ItemResource apple = ItemResource.of(Items.APPLE);
        helper.assertTrue(ContainerLogistics.findOffers(level, owner).equals(Map.of(stick, 90, apple, 3)), "two seals on a chest do not double it");
        helper.assertTrue(ContainerLogistics.findOffers(level, player(helper)).isEmpty(), "not the seals of others");
        removeSeals(helper, second);
        ((ISealConfigToggles) provider.getSeal()).setToggle(5, true);
        helper.assertTrue(ContainerLogistics.findOffers(level, owner).equals(Map.of(stick, 89, apple, 2)), "the last one stays");
        ((ISealConfigToggles) provider.getSeal()).setToggle(5, false);

        EntityThaumcraftGolem golem = golem(helper, owner, centre, golemOf(0, 0, 0, 0, 0));
        GolemHelper.getProvisionRequests(level).clear();
        ContainerLogistics toChest = new ContainerLogistics(1, owner.getInventory(), new SealPos(centre.east(4), Direction.WEST));
        toChest.broadcastChanges();
        helper.assertTrue(toChest.getOffers().get(stick) == 90 && toChest.slots.stream().noneMatch(Slot::hasItem), "the window hears of it");
        toChest.order(owner, stick, 70);
        helper.assertValueEqual(GolemHelper.getProvisionRequests(level).size(), 2, "a stack and the rest");
        work(helper, golem, "it brings both", () -> other.countItem(Items.STICK) >= 70, provider);
        toChest.order(owner, stick, 5);
        toChest.order(owner, stick, 5);
        work(helper, golem, "the same order twice", () -> other.countItem(Items.STICK) >= 80, provider);

        ContainerLogistics toPlayer = new ContainerLogistics(1, owner.getInventory());
        toPlayer.order(owner, apple, 100);
        toPlayer.order(owner, ItemResource.of(Items.DIAMOND), 1);
        helper.assertValueEqual(GolemHelper.getProvisionRequests(level).stream().filter(request -> !request.isInvalid()).count(), 1L, "only what there is");
        work(helper, golem, "it brings the apples", () -> level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(1.0)).stream()
                .anyMatch(item -> item.getItem().is(Items.APPLE) && item.getItem().getCount() == 3), provider);
        for (int i = 0; i < 300; i++) {
            provider.tickSealEntity(level);
            run(golem, 1);
        }
        helper.assertTrue(other.countItem(Items.STICK) == 80 && store.countItem(Items.STICK) == 10 && golem.getCarrying().getFirst().isEmpty(), "and then no more");
        removeSeals(helper, provider);
        golem.discard();
        clearItems(helper);
        helper.succeed();
    }

    /** Crouching with the bell opens the logistics for those who finished the research. */
    private static void golemBell(GameTestHelper helper) {
        BlockPos centre = fluidFloor(helper);
        ServerPlayer owner = novice(helper);
        owner.setPos(Vec3.atBottomCenterOf(centre));
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GOLEM_BELL.get()));
        UseOnContext onFloor = new UseOnContext(owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(centre.below()), Direction.UP, centre.below(), false));
        ItemStack bell = owner.getMainHandItem();
        helper.assertTrue(bell.onItemUseFirst(onFloor) == InteractionResult.PASS, "standing");
        owner.setShiftKeyDown(true);
        helper.assertTrue(bell.onItemUseFirst(onFloor) == InteractionResult.PASS, "without research");
        ThaumcraftCapabilities.getKnowledge(owner).addResearch("GOLEMLOGISTICS");
        helper.assertTrue(bell.onItemUseFirst(onFloor) == InteractionResult.PASS, "before it is finished");
        ItemThaumonomicon.learnWithParents(owner, "GOLEMLOGISTICS");
        helper.assertTrue(bell.onItemUseFirst(onFloor) == InteractionResult.SUCCESS, "with it");
        helper.succeed();
    }

    /** What 1.12 lost, doubled or never reached for want of a letter. */
    private static void oldBugsFixed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        clearItems(helper);
        ServerPlayer player = player(helper);
        player.getInventory().clearContent();

        // the part that the chest has stays when the player pays
        Container store = chest(helper, centre.west(), new ItemStack(Items.STICK));
        player.getInventory().add(new ItemStack(Items.STICK, 2));
        helper.assertTrue(InventoryUtils.consumeItemsFromAdjacentInventoryOrPlayer(level, centre, player, List.of(new ItemStack(Items.STICK, 2))), "paid");
        helper.assertTrue(store.countItem(Items.STICK) == 1 && player.getInventory().isEmpty(), "only once");

        // a finished golem waits for room in the press
        TileGolemBuilder press = device(helper, TABLE.above(4), ModBlocks.GOLEM_BUILDER.get(), Direction.UP, TileGolemBuilder.class);
        GolemProperties golem = golemOf(0, 0, 0, 0, 0);
        golem.generateComponents().forEach(part -> player.getInventory().add(part.copy()));
        helper.assertTrue(press.startCraft(golem.toLong(), player), "ordered");
        press.setItem(0, new ItemStack(Items.DIRT));
        press.cost = 0;
        for (int i = 0; i < 10; i++) {
            TileGolemBuilder.serverTick(level, press.getBlockPos(), press.getBlockState(), press);
        }
        helper.assertTrue(press.isBusy() && press.getItem(0).is(Items.DIRT), "no room yet");
        helper.assertFalse(press.startCraft(golem.toLong(), player), "one at a time");
        press.setItem(0, ItemStack.EMPTY);
        for (int i = 0; i < 5; i++) {
            TileGolemBuilder.serverTick(level, press.getBlockPos(), press.getBlockState(), press);
        }
        helper.assertTrue(!press.isBusy() && ItemStack.matches(press.getItem(0), ItemGolemPlacer.make(golem)), "there it is");
        press.setItem(0, ItemStack.EMPTY);
        level.removeBlock(press.getBlockPos(), false);

        // a pech hands nothing over twice: what fits on a stack is not in the next slot as well
        EntityPech pech = spawn(level, ModEntities.PECH.get(), centre.east(3));
        ContainerPech menu = new ContainerPech(1, player.getInventory(), pech);
        for (int deal = 0; deal < 500; deal++) {
            pech.setPechType(deal % 3);
            menu.getSlot(0).set(new ItemStack(Items.ENDER_PEARL));
            menu.clickMenuButton(player, ContainerPech.BUTTON_TRADE);
            for (int slot = 1; slot <= 4; slot++) {
                ItemStack bought = menu.getSlot(slot).getItem();
                for (int other = slot + 1; other <= 4; other++) {
                    helper.assertFalse(bought.isStackable() && ItemStack.isSameItemSameComponents(bought, menu.getSlot(other).getItem()), "twice " + bought);
                }
            }
            for (int slot = 1; slot <= 4; slot++) {
                menu.getSlot(slot).set(ItemStack.EMPTY);
            }
        }
        pech.discard();

        // books are enchanted, and Thaumcraft's own monsters may be champions
        int books = 0;
        for (int i = 0; i < 3000; i++) {
            ItemStack loot = LootBags.generate(0, level.getRandom(), level.registryAccess());
            helper.assertFalse(loot.is(Items.BOOK), "a plain book");
            books += loot.is(Items.ENCHANTED_BOOK) ? 1 : 0;
        }
        helper.assertTrue(books > 0, "enchanted books");
        for (var entry : Map.of(EntityType.ZOMBIE, 0, EntityType.WITCH, 1, ModEntities.TAINTACLE.get(), 2, ModEntities.INHABITED_ZOMBIE.get(), 3).entrySet()) {
            helper.assertValueEqual(entry.getKey().builtInRegistryHolder().getData(ModDataMaps.CHAMPIONS), entry.getValue(), entry.getKey() + " as a champion");
        }

        // cocoa is planted again on its log
        BlockPos pod = centre.offset(3, 0, 0);
        level.setBlock(pod.north(), Blocks.JUNGLE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pod, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.NORTH).setValue(CocoaBlock.AGE, 2), Block.UPDATE_CLIENTS);
        SealEntity harvest = seal(helper, pod.below(), Direction.UP, "harvest", player);
        EntityThaumcraftGolem farmer = golem(helper, player, centre, golemOf(0, 1, 1, 0, 0));
        work(helper, farmer, "it picks the pod", () -> level.isEmptyBlock(pod), harvest);
        farmer.holdItem(new ItemStack(Items.COCOA_BEANS));
        work(helper, farmer, "it plants cocoa", () -> level.getBlockState(pod).is(Blocks.COCOA)
                && level.getBlockState(pod).getValue(CocoaBlock.FACING) == Direction.NORTH, harvest);
        removeSeals(helper, harvest);
        farmer.discard();
        level.removeBlock(pod, false);
        level.removeBlock(pod.north(), false);
        level.removeBlock(centre.west(), false);
        clearItems(helper);
        helper.succeed();
    }

    private static <T extends EntityPlacedConstruct> T place(GameTestHelper helper, ServerPlayer owner, Item item, BlockPos pos, Class<T> type) {
        ItemStack stack = new ItemStack(item, 2);
        owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        stack.onItemUseFirst(new UseOnContext(owner, InteractionHand.MAIN_HAND, hit));
        helper.assertValueEqual(stack.getCount(), 1, "one is used");
        stack.onItemUseFirst(new UseOnContext(owner, InteractionHand.MAIN_HAND, hit));
        helper.assertValueEqual(stack.getCount(), 1, "no room for another");
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return helper.getLevel().getEntitiesOfClass(type, new AABB(pos)).getFirst();
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(16.0)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** The basic turret loads itself, shoots at monsters only, and gives back what it has, once. */
    private static void turretShoots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper, Blocks.STONE);
        clearItems(helper);
        ServerPlayer owner = player(helper);
        owner.setPos(Vec3.atBottomCenterOf(centre.offset(5, 0, 5)));
        level.setBlock(centre.below(), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP), Block.UPDATE_CLIENTS);
        DispenserBlockEntity dispenser = (DispenserBlockEntity) level.getBlockEntity(centre.below());
        dispenser.setItem(2, new ItemStack(Items.STICK));
        dispenser.setItem(4, new ItemStack(Items.SPECTRAL_ARROW, 20));
        level.setBlock(centre.north(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        EntityTurretCrossbow turret = place(helper, owner, ModItems.TURRET_BASIC.get(), centre, EntityTurretCrossbow.class);
        helper.assertTrue(turret.isOwner(owner), "it knows whose it is");
        Cow cow = spawn(level, EntityType.COW, centre.west(2));
        run(turret, 60);
        helper.assertTrue(turret.getMainHandItem().is(Items.SPECTRAL_ARROW) && dispenser.getItem(4).isEmpty(), "loaded from below");
        helper.assertTrue(turret.getTarget() == null, "it leaves animals alone");
        Husk husk = spawn(level, EntityType.HUSK, centre.south(5));
        husk.setNoAi(true);
        run(turret, 200);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, new AABB(centre).inflate(4.0));
        helper.assertTrue(turret.getTarget() == husk && !arrows.isEmpty() && turret.getMainHandItem().getCount() == 20 - arrows.size(), "it shoots: " + arrows.size());
        helper.assertTrue(arrows.stream().allMatch(arrow -> arrow instanceof SpectralArrow && arrow.getDeltaMovement().z > 1.5 && level.isEmptyBlock(arrow.blockPosition())),
                "real arrows at the husk, not into the wall behind");
        arrows.forEach(Entity::discard);
        husk.discard();
        cow.discard();

        int left = turret.getMainHandItem().getCount();
        ContainerConstruct menu = new ContainerConstruct(1, owner.getInventory(), turret);
        helper.assertTrue(menu.stillValid(owner) && menu.quickMoveStack(owner, 0).getCount() == left && turret.getMainHandItem().isEmpty(), "taken out");
        owner.getInventory().add(new ItemStack(Items.STICK));
        for (int slot = 1; slot < menu.slots.size(); slot++) {
            menu.quickMoveStack(owner, slot);
        }
        helper.assertTrue(turret.getMainHandItem().is(Items.SPECTRAL_ARROW) && turret.getMainHandItem().getCount() == left, "only arrows go in");
        helper.assertFalse(menu.clickMenuButton(owner, 1), "it has no buttons");

        ServerPlayer stranger = player(helper);
        stranger.setShiftKeyDown(true);
        turret.interact(stranger, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(turret.isAlive(), "not for strangers");
        owner.setShiftKeyDown(true);
        turret.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(turret.isRemoved() && !menu.stillValid(owner) && dropped(helper, ModItems.TURRET_BASIC.get()) == 1
                && dropped(helper, Items.SPECTRAL_ARROW) == left, "back in its box");
        clearItems(helper);

        for (int i = 0; i < 20; i++) { // 1.12 dropped them twice every now and then
            EntityTurretCrossbow victim = place(helper, owner, ModItems.TURRET_BASIC.get(), centre, EntityTurretCrossbow.class);
            victim.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ARROW, 7));
            victim.hurtServer(level, level.damageSources().playerAttack(stranger), 1000.0F);
            helper.assertValueEqual(dropped(helper, Items.ARROW), 7, "arrows of a broken one");
            victim.discard();
            clearItems(helper);
        }
        helper.succeed();
    }

    /** The advanced one goes for what its owner ticks, and with the last button for friends only. */
    private static void turretChooses(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper, Blocks.STONE);
        clearItems(helper);
        ServerPlayer owner = player(helper);
        owner.setPos(Vec3.atBottomCenterOf(centre.offset(5, 0, 5)));
        EntityTurretCrossbowAdvanced turret = place(helper, owner, ModItems.TURRET_ADVANCED.get(), centre, EntityTurretCrossbowAdvanced.class);
        turret.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ARROW, 64));
        Husk husk = spawn(level, EntityType.HUSK, centre.south(5));
        husk.setNoAi(true);
        Cow cow = spawn(level, EntityType.COW, centre.west(3));
        Wolf wolf = spawn(level, EntityType.WOLF, centre.east(3));
        wolf.tame(owner);
        ContainerConstruct menu = new ContainerConstruct(1, owner.getInventory(), turret);
        Supplier<LivingEntity> chosen = () -> {
            for (int i = 0; i < 300 && turret.getTarget() == null; i++) {
                run(turret, 1);
            }
            run(turret, 30);
            return turret.getTarget();
        };
        helper.assertTrue(chosen.get() == husk, "monsters by default");
        menu.clickMenuButton(owner, 2);
        helper.assertTrue(!turret.isTargeting(1) && chosen.get() == null, "nothing");
        menu.clickMenuButton(owner, 1);
        helper.assertTrue(chosen.get() == cow, "animals, but not its owner's");
        menu.clickMenuButton(owner, 4);
        helper.assertTrue(chosen.get() == wolf, "its owner's, but no others");
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        turret.saveWithoutId(saved);
        EntityTurretCrossbowAdvanced loaded = new EntityTurretCrossbowAdvanced(ModEntities.TURRET_ADVANCED.get(), level);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(loaded.isTargeting(0) && !loaded.isTargeting(1) && loaded.isTargeting(3), "saved");
        level.getEntitiesOfClass(AbstractArrow.class, new AABB(centre).inflate(12.0)).forEach(Entity::discard);
        List.of(turret, husk, cow, wolf).forEach(Entity::discard);
        helper.succeed();
    }

    /** The arcane rail carries a signal, puts turrets to sleep, and does nothing to carts. */
    private static void arcaneRail(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper, Blocks.STONE);
        BlockState rail = ModBlocks.ACTIVATOR_RAIL.get().defaultBlockState().setValue(BlockArcaneRail.SHAPE, RailShape.EAST_WEST);
        for (int x = -4; x <= 6; x++) {
            level.setBlockAndUpdate(centre.east(x), rail);
        }
        ServerPlayer owner = player(helper);
        owner.setPos(Vec3.atBottomCenterOf(centre.offset(5, 0, 5)));
        EntityTurretCrossbow turret = place(helper, owner, ModItems.TURRET_BASIC.get(), centre.above(), EntityTurretCrossbow.class);
        turret.setPos(Vec3.atBottomCenterOf(centre));
        run(turret, 2);
        helper.assertFalse(turret.isNoAi(), "awake");
        level.setBlockAndUpdate(centre.offset(-4, 0, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
        List<Boolean> powered = IntStream.rangeClosed(-4, 6).mapToObj(x -> level.getBlockState(centre.east(x)).getValue(BlockArcaneRail.POWERED)).toList();
        helper.assertValueEqual(powered, IntStream.rangeClosed(-4, 6).mapToObj(x -> x <= 4).toList(), "eight rails further");
        run(turret, 2);
        helper.assertTrue(turret.isNoAi(), "asleep");
        AbstractMinecart cart = spawn(level, EntityType.MINECART, centre);
        helper.assertTrue(turret.startRiding(cart), "it rides");
        cart.setDeltaMovement(0.3, 0.0, 0.0);
        for (int i = 0; i < 5; i++) {
            cart.tick();
        }
        helper.assertTrue(turret.getVehicle() == cart && cart.getX() > centre.getX() + 1.0, "and is not thrown out");
        level.setBlockAndUpdate(centre.offset(-4, 0, 1), Blocks.AIR.defaultBlockState());
        run(turret, 2);
        helper.assertFalse(turret.isNoAi(), "awake again");
        List.of(turret, cart).forEach(Entity::discard);
        for (int x = -4; x <= 6; x++) {
            level.setBlock(centre.east(x), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.succeed();
    }

    /** The bore digs out a wall of ore, takes vis for it, loses nothing, and turns when its owner hits it. */
    private static void arcaneBore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer owner = player(helper);
        for (boolean infused : new boolean[] {false, true}) {
            BlockPos centre = fluidFloor(helper, Blocks.STONE);
            clearItems(helper);
            owner.setPos(Vec3.atBottomCenterOf(centre.west(5)));
            owner.setYRot(-90.0F);
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(2, 0, -1), centre.offset(3, 2, 1))) {
                level.setBlock(p, Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            Container chest = chest(helper, centre.west());
            EntityArcaneBore bore = place(helper, owner, ModItems.TURRET_BORE.get(), centre, EntityArcaneBore.class);
            ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
            if (infused) {
                EnumInfusionEnchantment.addInfusionEnchantment(pickaxe, EnumInfusionEnchantment.BURROWING, 1);
                EnumInfusionEnchantment.addInfusionEnchantment(pickaxe, EnumInfusionEnchantment.DESTRUCTIVE, 1);
            }
            bore.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
            helper.assertValueEqual(bore.getFacing(), Direction.EAST, "facing");
            helper.assertValueEqual(List.of(bore.getDigRadius(), bore.getDigDepth(), bore.getDigSpeed(Blocks.STONE.defaultBlockState())),
                    infused ? List.of(6, 64, 3) : List.of(4, 32, 3), "what it can do");
            AuraHelper.addVis(level, centre, 200.0F);
            run(bore, 100);
            helper.assertTrue(!bore.isActive() && chest.countItem(Items.RAW_IRON) == 0, "it waits for redstone");
            float vis = AuraHelper.getVis(level, centre);
            level.setBlock(centre.below(2), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            Supplier<Integer> left = () -> (int) BlockPos.betweenClosedStream(centre.offset(2, 0, -1), centre.offset(3, 2, 1)).filter(p -> !level.isEmptyBlock(p)).count();
            for (int i = 0; i < 6000 && left.get() > 0; i++) {
                run(bore, 1);
            }
            helper.assertValueEqual(left.get(), 0, "ores left");
            helper.assertValueEqual(chest.countItem(Items.RAW_IRON) + dropped(helper, Items.RAW_IRON), 18, "all of it, " + infused);
            helper.assertTrue(bore.isActive() && AuraHelper.getVis(level, centre) < vis, "it takes vis");
            bore.hurtServer(level, level.damageSources().playerAttack(owner), 5.0F);
            helper.assertTrue(bore.getHealth() == bore.getMaxHealth() && bore.getFacing() == Direction.WEST, "a push turns it: " + bore.getFacing());
            bore.discard();
            level.setBlock(centre.below(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(centre.west(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        clearItems(helper);
        helper.succeed();
    }

    /** Magical forests take the share of the land that their weight on the biome lists of 1.12 gave them, and nothing else. */
    private static void magicalForestShare(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Holder<MultiNoiseBiomeSourceParameterList> overworld = registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
        Holder<Biome> forest = registries.lookupOrThrow(Registries.BIOME).getOrThrow(BiomeHandler.MAGICAL_FOREST);
        Climate.Sampler sampler = RandomState.create(registries, NoiseGeneratorSettings.OVERWORLD, 1L).sampler();
        MultiNoiseBiomeSource plain = MultiNoiseBiomeSource.createFromPreset(overworld);
        MultiNoiseBiomeSource magical = MultiNoiseBiomeSource.createFromPreset(overworld);
        MultiNoiseBiomeSource off = MultiNoiseBiomeSource.createFromPreset(overworld);
        ((MagicalForests.Source) (Object) magical).thaumcraft$setMagicalForests(new MagicalForests(forest, 1L, 5));
        ((MagicalForests.Source) (Object) off).thaumcraft$setMagicalForests(new MagicalForests(forest, 1L, 0));
        helper.assertTrue(magical.possibleBiomes().contains(forest) && !plain.possibleBiomes().contains(forest), "possible biomes");

        TagKey<Biome> replaced = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest_replaces"));
        int[] land = new int[2], forests = new int[2];
        for (int x = -100; x < 100; x++) {
            for (int z = -100; z < 100; z++) {
                Holder<Biome> before = plain.getNoiseBiome(x * 97, 16, z * 97, sampler);
                Holder<Biome> after = magical.getNoiseBiome(x * 97, 16, z * 97, sampler);
                helper.assertTrue(off.getNoiseBiome(x * 97, 16, z * 97, sampler) == before, "none without a weight");
                if (!before.is(replaced)) {
                    helper.assertTrue(after == before, "stays " + before);
                    continue;
                }
                int cool = before.value().getBaseTemperature() < 0.3F ? 1 : 0;
                land[cool]++;
                forests[cool] += after.is(BiomeHandler.MAGICAL_FOREST) ? 1 : 0;
            }
        }
        float warm = forests[0] / (float) land[0], cool = forests[1] / (float) land[1];
        helper.assertTrue(Math.abs(warm - 5 / 65.0F) < 0.015F, "share of the warm land: " + warm + " of " + land[0]);
        helper.assertTrue(Math.abs(cool - 5 / 45.0F) < 0.025F, "share of the cool land: " + cool + " of " + land[1]);
        helper.succeed();
    }

    /** All that the magical forest is made of grows, and the big oaks hold their leaves. */
    private static void magicalForestGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RandomSource random = level.getRandom();
        for (int run = 0; run < 5; run++) {
            BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
            helper.assertTrue(new WorldGenBigMagicTree(level, random).generate(pos), "big oak");
            helper.assertTrue(level.getBlockState(pos).is(Blocks.OAK_LOG), "trunk");
            assertLeavesHold(helper, pos, Blocks.OAK_LEAVES, Blocks.OAK_LOG);
        }
        BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
        level.setBlock(pos.above(4), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertFalse(new WorldGenBigMagicTree(level, random).generate(pos), "no room");
        clearMeadow(helper, pos);

        pos = pos.atY(70); // some of the plants look for the ground from the bottom of the world of 1.12
        Registry<Biome> biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        Holder<Biome> before = level.getBiome(pos);
        Holder<Biome> forest = biomes.getOrThrow(BiomeHandler.MAGICAL_FOREST);
        BlockPos from = pos.offset(-12, -4, -12), to = pos.offset(12, 30, 12);
        FillBiomeCommand.fill(level, from, to, forest);
        try {
            helper.assertTrue(level.getBiome(pos).is(BiomeHandler.MAGICAL_FOREST), "a forest");
            meadow(helper, pos, Blocks.GRASS_BLOCK);
            for (int i = 0; i < 40; i++) {
                level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getValue(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest/flowers"))
                        .placeWithBiomeCheck(level, level.getChunkSource().getGenerator(), random, pos.offset(-8, 0, -8));
            }
            helper.assertTrue(BlockPos.betweenClosedStream(pos.offset(-8, 0, -8), pos.offset(8, 0, 8)).anyMatch(p -> level.getBlockState(p).is(BlockTags.FLOWERS)), "flowers grow");
            Map<String, Block> grown = Map.of("ambient_grass", ModBlocks.GRASS_AMBIENT.get(), "grass", Blocks.FERN,
                    "brown_mushrooms", Blocks.BROWN_MUSHROOM, "red_mushrooms", Blocks.RED_MUSHROOM, "rocks", Blocks.MOSSY_COBBLESTONE,
                    "trees", Blocks.OAK_LOG, "vishrooms", ModBlocks.VISHROOM.get(), "big_mushrooms", Blocks.MUSHROOM_STEM,
                    "brown_mushrooms_deep", Blocks.BROWN_MUSHROOM);
            for (var entry : grown.entrySet()) {
                // small mushrooms want shade or podzol
                meadow(helper, pos, entry.getValue() instanceof MushroomBlock ? Blocks.PODZOL : Blocks.GRASS_BLOCK);
                level.setBlock(pos, Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                int logs = count(helper, pos, entry.getValue());
                PlacedFeature feature = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                        .getValue(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "magical_forest/" + entry.getKey()));
                for (int i = 0; i < 400 && (i % 40 != 0 || count(helper, pos, entry.getValue()) == logs); i++) {
                    feature.placeWithBiomeCheck(level, level.getChunkSource().getGenerator(), random, pos.offset(-8, 0, -8));
                }
                helper.assertTrue(count(helper, pos, entry.getValue()) > logs, entry.getKey() + " grow");
            }
        } finally {
            FillBiomeCommand.fill(level, from, to, before);
            clearMeadow(helper, pos);
        }

        // the grass that makes motes is grass
        BlockPos grass = helper.absolutePos(TABLE);
        level.setBlockAndUpdate(grass, ModBlocks.GRASS_AMBIENT.get().defaultBlockState());
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(grass), Direction.UP, grass, false)));
        helper.assertTrue(level.getBlockState(grass).is(Blocks.FARMLAND), "tilled");
        level.setBlockAndUpdate(grass, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** The barrow stands on level ground only, with its spawners, urns and a chest that sometimes sits on TNT. */
    private static void mound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE).atY(100);
        BlockPos from = pos.offset(-1, -12, -1), to = pos.offset(19, 8, 19);
        Runnable ground = () -> BlockPos.betweenClosed(from, to).forEach(p ->
                level.setBlock(p, (p.getY() < pos.getY() - 1 ? Blocks.STONE : p.getY() < pos.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS));
        ground.run();
        level.setBlock(pos.offset(18, 2, 18), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pos.offset(18, 1, 18), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pos.offset(18, 0, 18), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertFalse(WorldGenMound.generate(level, level.getRandom(), pos), "too steep");
        helper.assertTrue(level.getBlockState(pos.offset(9, -8, 7)).is(Blocks.STONE), "nothing changed");

        int traps = 0;
        for (int run = 0; run < 30; run++) {
            ground.run();
            level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
            helper.assertTrue(WorldGenMound.generate(level, level.getRandom(), pos), "on a lawn");
            BlockPos chest = pos.offset(10, -8, 9);
            boolean trap = level.getBlockState(chest).is(Blocks.TRAPPED_CHEST);
            helper.assertTrue(trap || level.getBlockState(chest).is(Blocks.CHEST), "a chest");
            helper.assertTrue(level.getBlockState(chest.below(2)).is(Blocks.TNT) == trap, "TNT under a trap only");
            helper.assertTrue(((ChestBlockEntity) level.getBlockEntity(chest)).getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON, "with loot");
            helper.assertTrue(level.getBlockState(pos.offset(9, -8, 7)).getBlock() instanceof BlockLoot
                    && level.getBlockState(pos.offset(9, -8, 11)).getBlock() instanceof BlockLoot, "urns or crates");
            traps += trap ? 1 : 0;
        }
        helper.assertTrue(traps > 0 && traps < 30, "traps: " + traps + " of 30");
        for (var entry : Map.of(4, EntityType.SKELETON, 14, EntityType.ZOMBIE).entrySet()) {
            BlockPos at = pos.offset(4, -4, entry.getKey());
            Entity shown = ((SpawnerBlockEntity) level.getBlockEntity(at)).getSpawner().getOrCreateDisplayEntity(level, at);
            helper.assertTrue(shown != null && shown.getType() == entry.getValue(), "spawner of " + entry.getValue());
        }
        helper.assertTrue(BlockPos.betweenClosedStream(from, to).filter(p -> level.getBlockState(p).is(Blocks.IRON_BARS))
                .allMatch(p -> level.getBlockState(p).getValue(IronBarsBlock.NORTH) || level.getBlockState(p).getValue(IronBarsBlock.EAST)), "bars reach the walls");
        BlockPos.betweenClosed(from, to).forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE));
        clearItems(helper);
        helper.succeed();
    }


    private static int run(ServerPlayer player, String command) {
        CommandSourceStack source = player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        try {
            return player.level().getServer().getCommands().getDispatcher().execute(command, source);
        } catch (CommandSyntaxException e) {
            return -1;
        }
    }

    private static void commandTeaches(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        ResearchEntry child = ResearchCategories.getResearch(player).stream()
                .filter(e -> e.parents().stream().anyMatch(p -> ResearchCategories.getResearch(player, ResearchEntry.cleanKey(p)) != null)).findFirst().orElseThrow();
        String parent = child.parents().stream().map(ResearchEntry::cleanKey).filter(p -> ResearchCategories.getResearch(player, p) != null).findFirst().orElseThrow();
        helper.assertValueEqual(run(player, "tc research @s " + child.key()), 1, "give");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, child.key()), child.key() + " is known");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, parent), parent + " as well");
        helper.assertValueEqual(run(player, "thaum research @s revoke " + parent), 1, "revoke");
        helper.assertFalse(ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(child.key()), "the children go with it");
        helper.assertValueEqual(run(player, "thaumcraft research @s NOTHING"), -1, "no such research");

        helper.assertValueEqual(run(player, "thaumcraft research @s all"), 1, "all");
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, entry.key()), entry.key() + " is known");
        }
        run(player, "thaumcraft research @s reset");
        helper.assertFalse(ThaumcraftCapabilities.isResearchComplete(player, child.key()), "forgotten");

        run(player, "thaumcraft warp @s set 7 PERM");
        run(player, "thaumcraft warp @s set 0");
        run(player, "thaumcraft warp @s set 0 TEMP");
        run(player, "thaumcraft warp @s add 5 TEMP");
        PlayerWarp warp = ThaumcraftCapabilities.getWarp(player);
        helper.assertValueEqual(warp, new PlayerWarp(7, 0, 5, 12), "warp");
        CommandSourceStack stranger = player.createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
        helper.assertFalse(helper.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("thaumcraft").canUse(stranger), "only for operators");
        helper.succeed();
    }

    private static void researchReloads(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        List<ResearchEntry> before = List.copyOf(ResearchCategories.getResearch(player));
        helper.assertFalse(ResearchCategories.isReplaced(player.registryAccess()), "as loaded with the world");
        helper.assertValueEqual(run(player, "thaumcraft reload"), before.size(), "entries read");
        helper.assertTrue(ResearchCategories.isReplaced(player.registryAccess()), "who joins now is told");
        List<ResearchEntry> after = List.copyOf(ResearchCategories.getResearch(player));
        helper.assertValueEqual(after.stream().map(ResearchEntry::key).collect(java.util.stream.Collectors.toSet()),
                before.stream().map(ResearchEntry::key).collect(java.util.stream.Collectors.toSet()), "the same research");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        ResearchReloadPayload.STREAM_CODEC.encode(buf, new ResearchReloadPayload(after));
        Thaumcraft.LOGGER.info("research payload: {} bytes", buf.readableBytes());
        helper.assertValueEqual(ResearchReloadPayload.STREAM_CODEC.decode(buf).entries().size(), after.size(), "entries sent");
        helper.succeed();
    }

    private static void researchEventStops(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        String key = ResearchCategories.getResearch(player).stream().filter(e -> e.parents().isEmpty()).findFirst().orElseThrow().key();
        boolean[] stop = {true};
        NeoForge.EVENT_BUS.addListener(ResearchEvent.Research.class, event -> {
            if (event.getEntity() == player && stop[0]) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(ResearchEvent.Knowledge.class, event -> {
            if (event.getEntity() == player && stop[0]) event.setCanceled(true);
        });
        helper.assertFalse(ResearchManager.completeResearch(player, key), "cancelled");
        ResearchManager.addKnowledge(player, KnowledgeType.THEORY, "BASICS", 5);
        helper.assertFalse(ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(key), "not known");
        helper.assertValueEqual(ThaumcraftCapabilities.getKnowledge(player).getKnowledgeRaw(KnowledgeType.THEORY, "BASICS"), 0, "no theory");
        stop[0] = false;
        helper.assertTrue(ResearchManager.completeResearch(player, key), "goes on");
        ResearchManager.addKnowledge(player, KnowledgeType.THEORY, "BASICS", 5);
        helper.assertValueEqual(ThaumcraftCapabilities.getKnowledge(player).getKnowledgeRaw(KnowledgeType.THEORY, "BASICS"), 5, "theory");
        helper.succeed();
    }

    private static void labelKeepsPhial(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        InventoryMenu menu = player.inventoryMenu;
        ItemStack phial = ModItems.PHIAL.get().makeStack(Aspect.FIRE);
        menu.getCraftSlots().setItem(0, new ItemStack(ModItems.LABEL.get(), 2));
        menu.getCraftSlots().setItem(1, phial.copy());
        menu.slotsChanged(menu.getCraftSlots());
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(ModItems.LABEL.get()), "a label: " + menu.getCarried());
        helper.assertTrue(ItemStack.matches(menu.getCraftSlots().getItem(1), phial), "the phial stays: " + menu.getCraftSlots().getItem(1));
        helper.assertValueEqual(menu.getCraftSlots().getItem(0).getCount(), 1, "blank labels left");

        List<Component> lines = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new ItemTooltipEvent(phial, player, lines, TooltipFlag.NORMAL, Item.TooltipContext.EMPTY));
        helper.assertTrue(lines.stream().anyMatch(line -> line.getString().equals(Aspect.FIRE.getName() + " x10")), "the tooltip tells what is inside: " + lines);
        helper.succeed();
    }
    /** Amounts from the blueprints of 1.12 ConfigRecipes. */
    private static void blueprintParts(GameTestHelper helper) {
        Map<String, String> parts = Map.of(
                "infernalfurnace", "12 nether_bricks 12 obsidian 1 iron_bars 1 lava_bucket = infernal_furnace",
                "infusionaltar", "8 stone_arcane 1 pedestal_arcane 1 infusion_matrix = pillar_arcane",
                "infusionaltarancient", "8 stone_ancient 1 pedestal_ancient 1 infusion_matrix = pillar_ancient",
                "infusionaltareldritch", "8 stone_eldritch_tile 1 pedestal_eldritch 1 infusion_matrix = pillar_eldritch",
                "thaumatorium", "2 metal_alchemical 1 crucible = thaumatorium",
                "golempress", "1 iron_bars 1 cauldron 1 piston 1 anvil 1 table_stone = golem_builder");
        helper.assertValueEqual(ModDustTriggers.BLUEPRINTS.size(), parts.size(), "blueprints");
        parts.forEach((id, expected) -> {
            DustTriggerMultiblock structure = ModDustTriggers.BLUEPRINTS.get(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, id));
            Set<String> found = structure.ingredients().stream().map(s -> s.getCount() + " " + path(s)).collect(Collectors.toSet());
            String[] sides = expected.split(" = ");
            helper.assertValueEqual(found, Set.of(sides[0].split(" (?=\\d)")), id);
            helper.assertValueEqual(path(structure.result()), sides[1], id + " result");
        });
        helper.succeed();
    }

    private static String path(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    /** Nothing in the game may show the key of a text in place of the text. */
    private static void namesAreTranslated(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        Set<String> missing = new TreeSet<>();
        BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(ModGameTests::isOurs).forEach(stack ->
                stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), player, TooltipFlag.NORMAL).forEach(line -> untranslated(line, missing)));
        BuiltInRegistries.BLOCK.stream().filter(block -> isOurs(BuiltInRegistries.BLOCK.getKey(block))).forEach(block -> untranslated(block.getName(), missing));
        BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> isOurs(BuiltInRegistries.ENTITY_TYPE.getKey(type)))
                .forEach(type -> untranslated(type.getDescription(), missing));
        BuiltInRegistries.MOB_EFFECT.stream().filter(effect -> isOurs(BuiltInRegistries.MOB_EFFECT.getKey(effect)))
                .forEach(effect -> untranslated(effect.getDisplayName(), missing));
        NeoForgeRegistries.FLUID_TYPES.stream().filter(type -> isOurs(NeoForgeRegistries.FLUID_TYPES.getKey(type)))
                .forEach(type -> untranslated(type.getDescription(), missing));
        Aspect.aspects.values().forEach(aspect -> untranslated(aspect.getLocalizedDescription(), missing));
        ResearchCategories.getResearch(player).forEach(entry -> untranslated(entry.getLocalizedName(), missing));
        ResearchCategories.CATEGORIES.keySet().forEach(category -> untranslated(Component.translatable("tc.research_category." + category), missing));
        for (EnumGolemTrait trait : EnumGolemTrait.values()) {
            untranslated(trait.getLocalizedName(), missing);
            untranslated(trait.getLocalizedDescription(), missing);
        }
        GolemMaterial.getMaterials().forEach(material -> {
            untranslated(material.getLocalizedName(), missing);
            untranslated(material.getLocalizedDescription(), missing);
        });
        Stream.of(GolemHead.getHeads(), GolemArm.getArms(), GolemLeg.getLegs(), GolemAddon.getAddons()).<GolemPart>flatMap(List::stream)
                .filter(part -> !part.key.equalsIgnoreCase("none")).forEach(part -> { // it has no icon to point at
            untranslated(part.getLocalizedName(), missing);
            untranslated(part.getLocalizedDescription(), missing);
        });
        for (String key : FocusEngine.getElements()) {
            if (FocusEngine.getElement(key) instanceof FocusNode node && !(node instanceof FocusMediumRoot)) {
                untranslated(Component.translatable(node.getUnlocalizedName()), missing);
                untranslated(Component.translatable(node.getUnlocalizedText()), missing);
                node.getSettingList().forEach(setting -> untranslated(node.getSetting(setting).getLocalizedName(), missing));
            }
        }
        helper.assertValueEqual(missing, Set.of(), "keys without a text");
        helper.succeed();
    }

    private static boolean isOurs(ItemStack stack) {
        return isOurs(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static boolean isOurs(Identifier id) {
        return id.getNamespace().equals(Thaumcraft.MODID);
    }

    private static void untranslated(Component text, Set<String> missing) {
        if (text.getContents() instanceof TranslatableContents contents) {
            if (!Language.getInstance().has(contents.getKey())) {
                missing.add(contents.getKey());
            }
            for (Object argument : contents.getArgs()) {
                if (argument instanceof Component inner) {
                    untranslated(inner, missing);
                }
            }
        }
        text.getSiblings().forEach(sibling -> untranslated(sibling, missing));
    }

    /** Creatures of today that think with their brain attack as well once they are tainted. */
    private static void taintedBrains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        for (EntityType<? extends PathfinderMob> type : List.of(EntityType.AXOLOTL, EntityType.FROG, EntityType.GOAT, EntityType.ARMADILLO, EntityType.CAMEL,
                EntityType.SNIFFER, EntityType.HOGLIN)) {
            PathfinderMob mob = spawn(level, type, centre);
            EntityUtils.makeTainted(mob);
            Husk husk = spawn(level, EntityType.HUSK, centre.south(2));
            husk.setNoAi(true);
            mob.setOnGround(true);
            mob.setTarget(husk);
            helper.assertTrue(mob.getTarget() == husk, type + " forgets whom it is after");
            for (int i = 0; i < 200 && husk.getHealth() == husk.getMaxHealth(); i++) {
                run(mob, 1);
            }
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), type + " does not attack");
            husk.discard();
            mob.discard();
        }
        helper.succeed();
    }

    /** Every language asks for the same numbers and names as the English text, and has no broken colours. */
    private static void languagesMatch(GameTestHelper helper) {
        JsonObject english = language("en_us");
        for (String code : List.of("de_de", "fr_fr", "ja_jp", "ko_kr", "nl_nl", "ru_ru", "zh_cn", "zh_tw")) {
            language(code).entrySet().forEach(entry -> {
                String text = entry.getValue().getAsString();
                helper.assertFalse(text.contains("\u00C2\u00A7"), code + " " + entry.getKey() + " has a broken colour");
                if (english.has(entry.getKey())) {
                    helper.assertValueEqual(arguments(text), arguments(english.get(entry.getKey()).getAsString()), code + " " + entry.getKey());
                }
            });
        }
        helper.succeed();
    }

    private static JsonObject language(String code) {
        try (var in = new InputStreamReader(Thaumcraft.class.getResourceAsStream("/assets/thaumcraft/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> arguments(String text) {
        return Pattern.compile("%(\\d\\$)?[sd]").matcher(text).results().map(MatchResult::group).sorted().toList();
    }

    private static void gearNumbers(GameTestHelper helper) {
        // damage and speed on top of the 1 and the 4 of a bare hand
        Object[][] tools = {
                {ModItems.THAUMIUM_SWORD, 5.5, -2.4, 500}, {ModItems.THAUMIUM_AXE, 8.0, -3.0, 500}, {ModItems.THAUMIUM_PICK, 3.5, -2.8, 500},
                {ModItems.THAUMIUM_SHOVEL, 4.0, -3.0, 500}, {ModItems.THAUMIUM_HOE, 0.0, -0.5, 500},
                {ModItems.ELEMENTAL_SWORD, 6.0, -2.4, 1500}, {ModItems.ELEMENTAL_AXE, 8.0, -3.0, 1500}, {ModItems.ELEMENTAL_PICK, 4.0, -2.8, 1500},
                {ModItems.ELEMENTAL_SHOVEL, 4.5, -3.0, 1500}, {ModItems.ELEMENTAL_HOE, 0.0, 0.0, 1500}, {ModItems.PRIMAL_CRUSHER, 7.5, -2.8, 500},
                {ModItems.VOID_SWORD, 6.0, -2.4, 150}, {ModItems.VOID_AXE, 8.0, -3.0, 150}, {ModItems.VOID_PICK, 4.0, -2.8, 150},
                {ModItems.VOID_SHOVEL, 4.5, -3.0, 150}, {ModItems.VOID_HOE, 0.0, 0.0, 150}};
        for (Object[] tool : tools) {
            ItemStack stack = new ItemStack((ItemLike) tool[0]);
            assertClose(helper, attribute(stack, Attributes.ATTACK_DAMAGE, EquipmentSlot.MAINHAND), (double) tool[1], "damage of " + stack);
            assertClose(helper, attribute(stack, Attributes.ATTACK_SPEED, EquipmentSlot.MAINHAND), (double) tool[2], "speed of " + stack);
            helper.assertValueEqual(stack.getMaxDamage(), (int) tool[3], "durability of " + stack);
        }
        Object[][] armor = {
                {ModItems.THAUMIUM_HELM, 2.0, 275}, {ModItems.THAUMIUM_CHEST, 6.0, 400}, {ModItems.THAUMIUM_LEGS, 5.0, 375}, {ModItems.THAUMIUM_BOOTS, 2.0, 325},
                {ModItems.FORTRESS_HELM, 3.0, 440}, {ModItems.FORTRESS_CHEST, 7.0, 640}, {ModItems.FORTRESS_LEGS, 6.0, 600},
                {ModItems.VOID_ROBE_HELM, 4.0, 198}, {ModItems.VOID_ROBE_CHEST, 9.0, 288}, {ModItems.VOID_ROBE_LEGS, 7.0, 270},
                {ModItems.VOID_HELM, 3.0, 110}, {ModItems.VOID_CHEST, 8.0, 160}, {ModItems.VOID_LEGS, 6.0, 150}, {ModItems.VOID_BOOTS, 3.0, 130},
                {ModItems.CLOTH_CHEST, 3.0, 400}, {ModItems.CLOTH_LEGS, 2.0, 375}, {ModItems.CLOTH_BOOTS, 1.0, 325}, {ModItems.GOGGLES, 1.0, 350}};
        for (Object[] piece : armor) {
            ItemStack stack = new ItemStack((ItemLike) piece[0]);
            EquipmentSlot slot = stack.get(DataComponents.EQUIPPABLE).slot();
            assertClose(helper, attribute(stack, Attributes.ARMOR, slot), (double) piece[1], "armor of " + stack);
            helper.assertValueEqual(stack.getMaxDamage(), (int) piece[2], "durability of " + stack);
        }
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        helper.assertTrue(new ItemStack(ModItems.THAUMIUM_PICK.get()).isCorrectToolForDrops(obsidian), "thaumium mines obsidian");
        helper.assertTrue(new ItemStack(ModItems.THAUMIUM_PICK.get()).isValidRepairItem(new ItemStack(ModItems.INGOT_THAUMIUM.get())), "thaumium mends thaumium");
        helper.assertTrue(new ItemStack(ModItems.CLOTH_CHEST.get()).isValidRepairItem(new ItemStack(ModItems.FABRIC.get())), "fabric mends robes");
        helper.assertTrue(new ItemStack(ModItems.GOGGLES.get()).isValidRepairItem(new ItemStack(ModItems.INGOT_BRASS.get())), "brass mends goggles");
        ItemStack ingot = new ItemStack(ModItems.INGOT_VOID.get());
        ItemStack stick = new ItemStack(Items.STICK);
        CraftingInput grid = CraftingInput.of(3, 3, List.of(ingot, ingot, ingot, ItemStack.EMPTY, stick, ItemStack.EMPTY, ItemStack.EMPTY, stick, ItemStack.EMPTY));
        assertStack(helper, helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow().value().assemble(grid),
                ModItems.VOID_PICK.get(), 1, "pickaxe");
        helper.succeed();
    }

    private static void voidGear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = fluidFloor(helper);
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        List<ItemStack> gear = Stream.of(ModItems.VOID_AXE, ModItems.VOID_SWORD, ModItems.VOID_SHOVEL, ModItems.VOID_PICK, ModItems.VOID_HOE, ModItems.VOID_HELM)
                .map(item -> new ItemStack(item.get())).toList();
        for (ItemStack stack : gear) {
            stack.setDamageValue(10);
            for (player.tickCount = 1; player.tickCount <= 40; player.tickCount++) {
                stack.inventoryTick(level, player, null);
            }
            helper.assertValueEqual(stack.getDamageValue(), 8, "a point per second: " + stack);
            helper.assertValueEqual(PlayerEvents.getFinalWarp(stack, player), 1, "warp of " + stack);
        }
        ItemStack chest = new ItemStack(ModItems.VOID_CHEST.get());
        chest.setDamageValue(10);
        player.tickCount = 20;
        chest.inventoryTick(level, player, EquipmentSlot.CHEST);
        helper.assertValueEqual(chest.getDamageValue(), 8, "worn it mends twice as fast");

        Cow cow = spawn(level, EntityType.COW, centre);
        ItemStack axe = gear.getFirst();
        helper.assertFalse(axe.getItem().onLeftClickEntity(axe, player, cow), "the hit goes on");
        helper.assertValueEqual(cow.getEffect(MobEffects.WEAKNESS).getDuration(), 80, "sapped by the axe");
        cow.removeAllEffects();
        ItemStack sword = gear.get(1);
        sword.hurtEnemy(cow, player);
        helper.assertValueEqual(cow.getEffect(MobEffects.WEAKNESS).getDuration(), 60, "sapped by the sword");

        helper.assertValueEqual(WarpEvents.getWarpFromGear(player), 0, "nothing worn");
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        player.setItemInHand(InteractionHand.OFF_HAND, axe);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.HEAD, gear.get(5));
        helper.assertValueEqual(WarpEvents.getWarpFromGear(player), 3, "main hand and armor");
        cow.discard();
        helper.succeed();
    }

    private static void robesAndGoggles(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 2);
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        helper.assertFalse(EntityUtils.hasGoggles(player), "no goggles yet");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GOGGLES.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CLOTH_CHEST.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CLOTH_LEGS.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CLOTH_BOOTS.get()));
        helper.assertTrue(EntityUtils.hasGoggles(player), "goggles");
        assertClose(helper, CasterManager.getTotalVisDiscount(player), 0.13, "5 + 3 + 3 + 2 percent");
        ContainerArcaneWorkbench menu = open(tile, player);
        helper.assertValueEqual(menu.getVisCost(), 8, "10 vis less 13 percent");
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertValueEqual(tile.getAura(), 92, "and no more is spent");
        player.addEffect(new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 100, 1));
        assertClose(helper, CasterManager.getTotalVisDiscount(player), -0.07, "vis exhaustion");

        ItemStack robe = new ItemStack(ModItems.CLOTH_CHEST.get());
        DyedItemColor purple = robe.get(DataComponents.DYED_COLOR);
        helper.assertValueEqual(purple.rgb(), 0x6A3880, "colour of the cloth");
        ItemStack red = craft(helper, robe, new ItemStack(Items.RED_DYE));
        assertStack(helper, red, ModItems.CLOTH_CHEST.get(), 1, "dyed");
        helper.assertFalse(red.get(DataComponents.DYED_COLOR).equals(purple), "in another colour");
        helper.setBlock(TABLE, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, red);
        BlockPos cauldron = helper.absolutePos(TABLE);
        red.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(cauldron), Direction.UP, cauldron, false)));
        helper.assertValueEqual(red.get(DataComponents.DYED_COLOR), purple, "washed");
        helper.assertBlockProperty(TABLE, LayeredCauldronBlock.LEVEL, 2);
        helper.succeed();
    }

    private static void gogglesText(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.INFUSION_MATRIX.get());
        TileInfusionMatrix matrix = helper.getBlockEntity(TABLE, TileInfusionMatrix.class);
        List<Component> lines = matrix.getIGogglesText();
        helper.assertValueEqual(lines.size(), 2, "no loss while it rests");
        helper.assertTrue(lines.getFirst().getContents() instanceof TranslatableContents name && name.getKey().equals("stability.STABLE"), "stable: " + lines);
        helper.assertTrue(lines.get(1).getString().startsWith("0 "), "gain: " + lines);
        helper.succeed();
    }

    private static int spawnWeight(GameTestHelper helper, ResourceKey<Biome> biome, EntityType<?> type) {
        return helper.getLevel().registryAccess().getOrThrow(biome).value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                .filter(entry -> entry.value().type() == type).mapToInt(Weighted::weight).sum();
    }

    private static void mobSpawns(GameTestHelper helper) {
        helper.assertValueEqual(spawnWeight(helper, Biomes.PLAINS, ModEntities.BRAINY_ZOMBIE.get()), 10, "angry zombies in the plains");
        helper.assertValueEqual(spawnWeight(helper, Biomes.JUNGLE, ModEntities.BRAINY_ZOMBIE.get()), 0, "angry zombies in the jungle");
        helper.assertValueEqual(spawnWeight(helper, Biomes.NETHER_WASTES, ModEntities.FIREBAT.get()), 10, "firebats in the nether");
        helper.assertValueEqual(spawnWeight(helper, Biomes.NETHER_WASTES, ModEntities.WISP.get()), 5, "wisps in the nether");
        helper.assertValueEqual(spawnWeight(helper, Biomes.PLAINS, ModEntities.FIREBAT.get()), SpecialDates.isHalloween() ? 5 : 0, "firebats in the plains");
        helper.succeed();
    }

    private static void fluxTaint(GameTestHelper helper) {
        MobEffect taint = ModMobEffects.FLUX_TAINT.get();
        helper.assertTrue(taint.shouldApplyEffectTickThisTick(80, 0) && !taint.shouldApplyEffectTickThisTick(60, 0)
                && taint.shouldApplyEffectTickThisTick(60, 1), "every 40 ticks, 20 at the second level");
        Cow cow = EntityType.COW.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        taint.applyEffectTick(helper.getLevel(), cow, 0);
        taint.applyEffectTick(helper.getLevel(), zombie, 0);
        assertClose(helper, cow.getMaxHealth() - cow.getHealth(), 1.0, "damage to a cow");
        assertClose(helper, zombie.getMaxHealth() - zombie.getHealth(), 0.0, "damage to a zombie");
        helper.succeed();
    }

    // ------------------------------------------------------------------------- research

    /** Everything the generated entries refer to exists, and all of them can be finished. */
    private static void researchEntries(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        RecipeMap recipes = helper.getLevel().recipeAccess().recipeMap();
        helper.assertTrue(ResearchCategories.getResearch(player).size() >= 46, "entries loaded");
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            String key = entry.key();
            helper.assertTrue(ResearchCategories.CATEGORIES.containsKey(entry.category()), key + ": category");
            helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, key), key + ": can not be finished");
            for (ResearchEntry.Stage stage : entry.stages()) {
                for (List<Identifier> group : stage.recipes()) {
                    for (Identifier id : group) {
                        helper.assertTrue(ModDustTriggers.BLUEPRINTS.containsKey(id)
                                || recipes.byKey(ResourceKey.create(Registries.RECIPE, id)) != null, key + ": no recipe " + id);
                    }
                }
                stage.requiredItems().forEach(i -> helper.assertTrue(!i.ingredient().isEmpty(), key + ": required item"));
                stage.requiredCraft().forEach(c -> helper.assertTrue(!ItemRef.stacks(c).isEmpty()
                        && ItemRef.stacks(c).stream().noneMatch(ItemStack::isEmpty), key + ": required craft " + c));
            }
        }
        // and nothing is locked behind research that does not exist
        for (RecipeHolder<?> holder : recipes.values()) {
            String research = switch (holder.value()) {
                case ArcaneRecipe r -> r.research();
                case CrucibleRecipe r -> r.research();
                case InfusionRecipe r -> r.research();
                default -> "";
            };
            helper.assertTrue(ThaumcraftCapabilities.knowsResearchStrict(player, research), holder.id() + ": locked behind " + research);
        }
        helper.succeed();
    }

    private static void researchLocks(GameTestHelper helper) {
        ServerPlayer novice = novice(helper);
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 1);
        helper.assertTrue(open(tile, novice).getSlot(0).getItem().isEmpty(), "arcane recipe without its research");
        ItemThaumonomicon.learnWithParents(novice, "BASEARTIFICE");
        assertStack(helper, open(tile, novice).getSlot(0).getItem(), ModItems.MECHANISM_SIMPLE.get(), 1, "arcane recipe after research");

        AspectList aspects = new AspectList().add(Aspect.MAGIC, 50).add(Aspect.EARTH, 50);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ServerPlayer other = novice(helper);
        helper.assertTrue(ThaumcraftCraftingManager.findMatchingCrucibleRecipe(helper.getLevel(), other, aspects, iron) == null, "crucible recipe without research");
        helper.assertTrue(ThaumcraftCraftingManager.findMatchingCrucibleRecipe(helper.getLevel(), null, aspects, iron) == null, "crucible recipe without a player");
        ItemThaumonomicon.learnWithParents(other, "METALLURGY");
        helper.assertTrue(ThaumcraftCraftingManager.findMatchingCrucibleRecipe(helper.getLevel(), other, aspects, iron) != null, "crucible recipe after research");
        helper.succeed();
    }

    private static void researchStages(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertTrue(!knowledge.isResearchKnown("FIRSTSTEPS"), "begun without having the book");
        ResearchManager.addResearch(player, "!gotthaumonomicon");
        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertValueEqual(knowledge.getResearchStage("FIRSTSTEPS"), 1, "stage after opening the entry");

        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertValueEqual(knowledge.getResearchStage("FIRSTSTEPS"), 1, "stage without a workbench");
        EventHooks.firePlayerCraftingEvent(player, new ItemStack(ModBlocks.ARCANE_WORKBENCH), new SimpleContainer(0));
        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertValueEqual(knowledge.getResearchStage("FIRSTSTEPS"), 2, "stage after crafting it");

        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertValueEqual(knowledge.getResearchStage("FIRSTSTEPS"), 2, "stage without observations");
        ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, "BASICS", 20);
        EventHooks.firePlayerCraftingEvent(player, new ItemStack(ModItems.THAUMOMETER.get()), new SimpleContainer(0));
        ResearchManager.advanceFromBook(player, "FIRSTSTEPS");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, "FIRSTSTEPS"), "finished");
        helper.assertValueEqual(knowledge.getKnowledgeRaw(KnowledgeType.OBSERVATION, "BASICS"), 4, "observations left");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, "KNOWLEDGETYPES"), "sibling finished along with it");

        // items are handed in
        ItemThaumonomicon.learnWithParents(player, "UNLOCKINFUSION");
        for (String key : List.of("ORE", "!ORECRYSTAL")) ResearchManager.addResearch(player, key);
        ItemThaumonomicon.learnWithParents(player, "ORE");
        ItemThaumonomicon.learnWithParents(player, "INFUSION");
        ResearchManager.advanceFromBook(player, "CRYSTALFARMER");
        ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, "BASICS", 64);
        ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, "AUROMANCY", 64);
        for (Aspect aspect : Aspect.getPrimalAspects()) {
            player.getInventory().add(ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect).copyWithCount(2));
        }
        ResearchManager.advanceFromBook(player, "CRYSTALFARMER");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, "CRYSTALFARMER"), "crystal farmer finished");
        helper.assertValueEqual(player.getInventory().countItem(ModItems.CRYSTAL_ESSENCE.get()), 6, "crystals left");

        // saved with the player
        var saved = PlayerKnowledge.CODEC.codec().encodeStart(NbtOps.INSTANCE, knowledge).getOrThrow();
        PlayerKnowledge loaded = PlayerKnowledge.CODEC.codec().parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertValueEqual(loaded.getResearchList(), knowledge.getResearchList(), "research after loading");
        helper.assertValueEqual(loaded.getResearchStage("FIRSTSTEPS"), knowledge.getResearchStage("FIRSTSTEPS"), "stage after loading");
        helper.assertTrue(loaded.addResearch("something else") && loaded.addKnowledge(KnowledgeType.THEORY, "BASICS", 1), "loaded knowledge can change");
        helper.succeed();
    }

    private static void scanning(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        BlockPos stone = new BlockPos(1, 1, 1);
        helper.setBlock(stone, Blocks.STONE);
        helper.assertTrue(ScanningManager.isThingStillScannable(player, helper.absolutePos(stone)), "stone is new");
        ScanningManager.scanTheThing(player, helper.absolutePos(stone));
        helper.assertTrue(knowledge.isResearchKnown("!minecraft:stone") && knowledge.isResearchKnown("!terra"), "stone and its aspect");
        int basics = knowledge.getKnowledgeRaw(KnowledgeType.OBSERVATION, "BASICS");
        helper.assertTrue(basics > 0, "observations");
        ScanningManager.scanTheThing(player, helper.absolutePos(stone));
        helper.assertValueEqual(knowledge.getKnowledgeRaw(KnowledgeType.OBSERVATION, "BASICS"), basics, "nothing the second time");
        helper.assertTrue(!ScanningManager.isThingStillScannable(player, helper.absolutePos(stone)), "stone is known");

        ScanningManager.scanTheThing(player, helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(2, 1, 2)));
        helper.assertTrue(knowledge.isResearchKnown("f_SPIDER") && knowledge.isResearchKnown("!minecraft:spider"), "spider");
        ScanningManager.scanTheThing(player, null);

        // a chest is looked into, and an ore opens its page
        BlockPos chest = new BlockPos(3, 1, 1);
        helper.setBlock(chest, Blocks.CHEST);
        helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(4, new ItemStack(ModBlocks.ORE_AMBER));
        ScanningManager.scanTheThing(player, helper.absolutePos(chest));
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, "ORE") && knowledge.isResearchKnown("!OREAMBER"), "amber in a chest");
        helper.succeed();
    }

    private static void thaumonomicon(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        BlockPos shelf = new BlockPos(1, 1, 1);
        helper.setBlock(shelf, Blocks.BOOKSHELF);
        BlockPos pos = helper.absolutePos(shelf);
        player.setPos(Vec3.atCenterOf(pos.above(2)));
        ItemStack dust = new ItemStack(ModItems.SALIS_MUNDUS.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        dust.onItemUseFirst(context);
        helper.assertValueEqual(dust.getCount(), 2, "dust before the dream");
        ResearchManager.addResearch(player, "!gotdream");
        dust.onItemUseFirst(context);
        helper.assertValueEqual(dust.getCount(), 1, "dust after the dream");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, shelf);
            helper.assertTrue(helper.getEntities(ModEntities.SPECIAL_ITEM.get(), shelf, 2.0).stream()
                    .anyMatch(item -> item.getItem().is(ModItems.THAUMONOMICON.get())), "hovering book");
        });
    }

    private static void researchWarp(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        ItemThaumonomicon.learnWithParents(player, "FIRSTSTEPS");
        helper.assertValueEqual(player.getData(ModAttachments.WARP), new PlayerWarp(), "harmless research");
        ItemThaumonomicon.learnWithParents(player, "UNLOCKELDRITCH");
        helper.assertValueEqual(player.getData(ModAttachments.WARP), new PlayerWarp(3, 2, 0, 5), "5 warp, the larger half permanent");
        helper.assertTrue(ThaumcraftCapabilities.isResearchComplete(player, "WARP"), "warp noticed");
        helper.assertTrue(Language.getInstance().has("research.WARP.warn"), "text of the first warning");

        WarpEvents.addWarp(player, WarpType.TEMPORARY, 2);
        WarpEvents.addWarp(player, WarpType.TEMPORARY, -5);
        helper.assertValueEqual(player.getData(ModAttachments.WARP), new PlayerWarp(3, 2, 0, 7), "temporary warp gone");
        helper.succeed();
    }

    private static void scanMagic(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 1);
        sword.enchant(enchantments.getOrThrow(Enchantments.LOOTING), 1);
        ScanningManager.scanTheThing(player, sword);
        helper.assertTrue(knowledge.isResearchKnown("!enchantment.minecraft:sharpness")
                && knowledge.isResearchKnown("!enchantment.minecraft:looting"), "both enchantments");

        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 1));
        ScanningManager.scanTheThing(player, cow);
        helper.assertFalse(ScanningManager.isThingStillScannable(player, cow), "cow is known");
        cow.addEffect(new MobEffectInstance(MobEffects.SPEED, 100));
        helper.assertTrue(ScanningManager.isThingStillScannable(player, cow), "a cow with an effect is new");
        ScanningManager.scanTheThing(player, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
        helper.assertTrue(knowledge.isResearchKnown("!effect.minecraft:speed"), "effect of the potion");
        helper.assertFalse(ScanningManager.isThingStillScannable(player, cow), "the same effect on a cow");
        helper.succeed();
    }

    private static void scanSky(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(TABLE.above(120))));
        player.setYRot(-90.0F); // that high no tree of another test hides the sky
        player.setXRot(-90.0F); // both the sun at noon and the moon at midnight are straight up
        Consumer<String> time = when -> helper.getLevel().getServer().getCommands()
                .performPrefixedCommand(helper.getLevel().getServer().createCommandSourceStack().withSuppressedOutput(), "time set " + when);
        // in ticks: "noon" is the next one, on the second day if the tests before took long, and the moon changes
        time.accept("6000");
        helper.runAfterDelay(2, () -> {
            player.getInventory().add(new ItemStack(Items.PAPER, 5));
            ScanningManager.scanTheThing(player, null);
            ItemThaumonomicon.learnWithParents(player, "CELESTIALSCANNING");
            ScanningManager.scanTheThing(player, null);
            helper.assertValueEqual(player.getInventory().countItem(Items.PAPER), 5, "paper without research or something to write with");
            player.getInventory().add(ModItems.SCRIBING_TOOLS.toStack());
            ScanningManager.scanTheThing(player, null);
            ScanningManager.scanTheThing(player, null);
            helper.assertValueEqual(player.getInventory().countItem(ModItems.CELESTIAL_NOTES.get("sun").get()), 1, "notes on the sun, once a day");
            helper.assertValueEqual(player.getInventory().countItem(Items.PAPER), 4, "paper left");
            time.accept("18000");
        });
        helper.runAfterDelay(4, () -> {
            ScanningManager.scanTheThing(player, null);
            player.setXRot(-20.0F);
            ScanningManager.scanTheThing(player, null);
            time.accept("6000");
            for (String variant : List.of("moon_1", "stars_4")) {
                helper.assertValueEqual(player.getInventory().countItem(ModItems.CELESTIAL_NOTES.get(variant).get()), 1, variant);
            }
            helper.succeed();
        });
    }

    private static void cruciblePipes(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TABLE);
        helper.setBlock(TABLE, ModBlocks.CRUCIBLE.get());
        TileCrucible crucible = helper.getBlockEntity(TABLE, TileCrucible.class);
        ResourceHandler<FluidResource> pipe = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, pos, Direction.NORTH);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(pipe.insert(FluidResource.of(Fluids.LAVA), 1000, transaction), 0, "lava taken");
            helper.assertValueEqual(pipe.insert(FluidResource.of(Fluids.WATER), 1500, transaction), 1000, "water taken");
            transaction.commit();
        }
        helper.assertValueEqual(crucible.getWater(), 1000, "water");
        crucible.aspects.add(Aspect.FIRE, 20).add(Aspect.FLUX, 10);
        helper.assertFalse(crucible.takeFromContainer(Aspect.FIRE, 1), "the crucible is no essentia source");
        float flux = AuraHelper.getFlux(helper.getLevel(), pos);
        crucible.spillRemnants();
        helper.assertValueEqual(crucible.getWater() + crucible.aspects.visSize(), 0, "left in the crucible");
        // a quarter of everything, and three quarters more of the flux
        assertClose(helper, AuraHelper.getFlux(helper.getLevel(), pos) - flux, 30 * 0.25F + 10 * 0.75F, "flux of the spill");
        helper.succeed();
    }

    private static void porousStone(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TABLE);
        BlockState stone = ModBlocks.STONE_POROUS.get().defaultBlockState();
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        int gravel = 0;
        for (int i = 0; i < 600; i++) {
            List<ItemStack> drops = Block.getDrops(stone, helper.getLevel(), pos, null, null, pickaxe);
            helper.assertValueEqual(drops.size(), 1, "drops of porous stone");
            if (drops.getFirst().is(Items.GRAVEL)) gravel++;
        }
        // one in fifteen is something better; five sigma around that
        helper.assertTrue(gravel > 529 && gravel < 591, "gravel " + gravel + " of 600");
        helper.succeed();
    }

    private static void milk(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        Incurable.add(player, new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 5000, 1, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 5000));
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        player.setItemInHand(InteractionHand.MAIN_HAND, milk);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        milk.finishUsingItem(helper.getLevel(), player);
        player.stopUsingItem();
        helper.assertFalse(player.hasEffect(MobEffects.SPEED), "milk still cures speed");
        helper.assertTrue(player.hasEffect(ModMobEffects.VIS_EXHAUST), "milk does not cure vis exhaustion");
        player.removeEffect(ModMobEffects.VIS_EXHAUST);
        helper.assertFalse(player.hasEffect(ModMobEffects.VIS_EXHAUST) || player.hasData(ModAttachments.INCURABLE), "other cures work");
        helper.succeed();
    }

    private static void warpEvents(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        WarpEvents.event(player, 16, 50);
        MobEffectInstance exhaust = player.getEffect(ModMobEffects.VIS_EXHAUST);
        helper.assertTrue(exhaust != null && exhaust.getDuration() == 5000 && exhaust.getAmplifier() == 3, "vis exhaustion: " + exhaust);
        WarpEvents.event(player, 24, 30);
        MobEffectInstance hunger = player.getEffect(ModMobEffects.UNNATURAL_HUNGER);
        helper.assertTrue(hunger != null && hunger.getDuration() == 5000 && hunger.getAmplifier() == 2, "hunger: " + hunger);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(player, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY));
        helper.assertValueEqual(player.getEffect(ModMobEffects.UNNATURAL_HUNGER).getAmplifier(), 2, "hunger after bread");
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(player, new ItemStack(Items.ROTTEN_FLESH), 0, ItemStack.EMPTY));
        hunger = player.getEffect(ModMobEffects.UNNATURAL_HUNGER);
        helper.assertTrue(hunger.getDuration() == 4400 && hunger.getAmplifier() == 1, "hunger after rotten flesh: " + hunger);
        helper.succeed();
    }

    private static void turnedStructure(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper);
        DustTriggerMultiblock trigger = new DustTriggerMultiblock("FIRSTSTEPS", new DustTriggerMultiblock.Part[][][] {{{
                new DustTriggerMultiblock.Part(() -> Blocks.STONE, Blocks.GOLD_BLOCK::defaultBlockState),
                new DustTriggerMultiblock.Part(() -> Blocks.DIRT, Blocks.IRON_BLOCK::defaultBlockState)}}});
        BlockPos base = helper.absolutePos(TABLE.above(20));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = base.relative(side, 3);
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            helper.assertTrue(trigger.getValidFace(level, player, pos, Direction.UP) == null, "half a structure");
            level.setBlockAndUpdate(pos.relative(side), Blocks.DIRT.defaultBlockState());
            IDustTrigger.Placement placement = trigger.getValidFace(level, player, pos, Direction.UP);
            helper.assertTrue(placement != null, "found facing " + side);
            trigger.execute(level, player, pos, placement, Direction.UP);
        }
        helper.succeedWhen(() -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos pos = base.relative(side, 3);
                helper.assertTrue(level.getBlockState(pos).is(Blocks.GOLD_BLOCK)
                        && level.getBlockState(pos.relative(side)).is(Blocks.IRON_BLOCK), "turned " + side);
            }
        });
    }

    private static void regeneration(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(TABLE));
        helper.assertTrue(level.getChunk(chunk.x(), chunk.z()).getExistingData(ModAttachments.REGENERATED.get())
                .orElse(Set.of()).contains(ModConfig.REGEN_KEY.get()), "the chunk knows it was generated with the mod");
        BlockPos corner = pillars(helper, Blocks.STONE);
        ChunkRegeneration.regenerate(level, chunk);
        helper.assertValueEqual(crystalsIn(level, corner), 0L, "crystals nobody asked for");
        ModConfig.REGEN_CRYSTALS.set(true);
        try {
            ChunkRegeneration.regenerate(level, chunk);
        } finally {
            ModConfig.REGEN_CRYSTALS.set(false);
        }
        helper.assertTrue(crystalsIn(level, corner) > 0, "no crystals regenerated");
        pillars(helper, Blocks.AIR);
        helper.succeed();
    }

    private static long crystalsIn(ServerLevel level, BlockPos corner) {
        return BlockPos.betweenClosedStream(corner.offset(-1, 0, -1), corner.offset(16, 110, 16))
                .filter(p -> level.getBlockState(p).getBlock() instanceof BlockCrystal).count();
    }

    // ------------------------------------------------------------------ research table

    private static void tableToResearchTable(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        ItemStack tools = ModItems.SCRIBING_TOOLS.toStack();
        tools.setDamageValue(7);
        helper.setBlock(TABLE, ModBlocks.TABLE_STONE.get());
        use(helper, player, tools);
        helper.assertBlockPresent(ModBlocks.TABLE_STONE.get(), TABLE);
        helper.setBlock(TABLE, ModBlocks.TABLE_WOOD.get());
        use(helper, player, new ItemStack(Items.STICK));
        helper.assertBlockPresent(ModBlocks.TABLE_WOOD.get(), TABLE);
        use(helper, player, tools);
        TileResearchTable table = helper.getBlockEntity(TABLE, TileResearchTable.class);
        helper.assertValueEqual(table.getItem(0).getDamageValue(), 7, "the same tools lie on the table");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "tools left the hand");
        helper.assertTrue(ResearchManager.hasCrafted(player, "thaumcraft:research_table"), "counts as crafted");
        helper.destroyBlock(TABLE);
        helper.assertItemEntityPresent(ModItems.SCRIBING_TOOLS.get(), TABLE, 2.0);
        helper.succeed();
    }

    private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        BlockPos pos = helper.absolutePos(TABLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.getLevel().getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static TileResearchTable researchTable(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.RESEARCH_TABLE.get());
        TileResearchTable table = helper.getBlockEntity(TABLE, TileResearchTable.class);
        table.setItem(0, ModItems.SCRIBING_TOOLS.toStack());
        table.setItem(1, new ItemStack(Items.PAPER, 64));
        return table;
    }

    /** A whole theory through the buttons of the menu. */
    private static void theory(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        TileResearchTable table = researchTable(helper);
        helper.setBlock(TABLE.offset(2, 1, 0), Blocks.BOOKSHELF);
        helper.setBlock(TABLE.offset(0, 0, 3), ModBlocks.STONE_ANCIENT_GLYPHED.get());
        helper.setBlock(TABLE.offset(0, 2, 0), Blocks.BEACON); // too high
        Set<String> aids = table.checkSurroundingAids();
        helper.assertValueEqual(aids, Set.of(AidBookshelf.class.getName(), AidGlyphedStone.class.getName()), "aids");

        ContainerResearchTable menu = new ContainerResearchTable(1, player.getInventory(), table);
        helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.DRAW_TWO), "nothing to draw without a theory");
        table.startNewTheory(player, aids);
        int start = ResearchTableData.getAvailableInspiration(player);
        helper.assertTrue(start > 5 && start <= 15, "inspiration of someone who knows everything: " + start);
        helper.assertValueEqual(table.data.inspiration, start - 2, "inspiration after two aids");
        helper.assertValueEqual(table.data.aidCards.size(), 7, "cards of the aids");
        helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.COMPLETE), "not complete yet");

        menu.clickMenuButton(player, ContainerResearchTable.DRAW_THREE);
        helper.assertValueEqual(table.data.cardChoices.size(), 2, "cards without a bonus draw");
        table.data.bonusDraws = 1;
        menu.clickMenuButton(player, ContainerResearchTable.DRAW_THREE);
        helper.assertValueEqual(table.data.cardChoices.size(), 3, "cards with a bonus draw");
        helper.assertValueEqual(table.data.bonusDraws, 0, "bonus draws left");
        helper.assertValueEqual(table.getItem(1).getCount(), 62, "paper left");

        // a card that needs what the player lacks, then one that works
        CardSculpting sculpting = new CardSculpting();
        sculpting.setSeed(42L);
        table.data.cardChoices.set(0, new ResearchTableData.CardChoice(CardSculpting.class.getName(), sculpting, false, false));
        helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.FIRST_CARD), "no clay");
        player.getInventory().add(new ItemStack(Items.CLAY_BALL, 3));
        helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.FIRST_CARD), "too soon after the last try");
        helper.runAfterDelay(1, () -> {
            waitForNextCard();
            helper.assertTrue(menu.clickMenuButton(player, ContainerResearchTable.FIRST_CARD), "card played");
            helper.assertValueEqual(player.getInventory().countItem(Items.CLAY_BALL), 2, "clay left");
            helper.assertValueEqual(table.getItem(0).getDamageValue(), 1, "ink used");
            helper.assertValueEqual(table.data.inspiration, start - 3, "inspiration used");
            helper.assertValueEqual(table.data.getTotal("GOLEMANCY"), 20, "progress");
            waitForNextCard();
            helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.FIRST_CARD), "one card of a hand");

            // what the table saves and sends to the clients
            CompoundTag saved = table.getUpdateTag(helper.getLevel().registryAccess());
            TileResearchTable copy = new TileResearchTable(table.getBlockPos(), table.getBlockState());
            copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
            helper.assertValueEqual(copy.data.categoryTotals, table.data.categoryTotals, "totals after loading");
            helper.assertValueEqual(copy.data.aidCards, table.data.aidCards, "aid cards after loading");
            helper.assertValueEqual(copy.data.cardChoices.size(), 3, "choices after loading");
            helper.assertTrue(copy.data.cardChoices.get(0).selected, "choice after loading");
            helper.assertValueEqual(copy.data.cardChoices.get(0).card.getSeed(), sculpting.getSeed(), "seed after loading");

            menu.clickMenuButton(player, ContainerResearchTable.CARD_DONE);
            helper.assertTrue(table.data.lastDraw.card == sculpting && table.data.cardChoices.isEmpty(), "card put aside");
            table.data.inspiration = 0;
            helper.assertFalse(menu.clickMenuButton(player, ContainerResearchTable.SCRAP), "a complete theory is not scrapped");
            int before = ThaumcraftCapabilities.getKnowledge(player).getKnowledgeRaw(KnowledgeType.THEORY, "GOLEMANCY");
            helper.assertTrue(menu.clickMenuButton(player, ContainerResearchTable.COMPLETE), "theory finished");
            helper.assertValueEqual(ThaumcraftCapabilities.getKnowledge(player).getKnowledgeRaw(KnowledgeType.THEORY, "GOLEMANCY") - before, 6,
                    "twenty per cent of a theory");
            helper.assertTrue(table.data == null, "the table is free again");
            helper.succeed();
        });
    }

    /** The table takes one card in a third of a second, in real time. A parked thread may wake up early. */
    private static void waitForNextCard() {
        for (long end = System.nanoTime() + 400_000_000L; System.nanoTime() < end;) {
            LockSupport.parkNanos(end - System.nanoTime());
        }
    }

    /** Every card can be made, drawn, sent, shown and played. */
    private static void theorycraftCards(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, "ALCHEMY", 64);
        TileResearchTable table = researchTable(helper);
        helper.assertValueEqual(TheorycraftManager.cards.size(), 33, "cards");
        List<String> neverDrawn = new ArrayList<>();
        for (Map.Entry<String, Class<? extends TheorycraftCard>> entry : TheorycraftManager.cards.entrySet()) {
            String name = entry.getValue().getSimpleName();
            table.startNewTheory(player, Set.of());
            table.data.inspiration = 5;
            table.data.categoryTotals.putAll(Map.of("BASICS", 10, "ALCHEMY", 30, "ARTIFICE", 20, "INFUSION", 5));
            player.getInventory().clearContent();
            player.getInventory().add(ModItems.CURIO_ANCIENT.toStack());
            player.setExperienceLevels(30);
            try {
                TheorycraftCard card = entry.getValue().getDeclaredConstructor().newInstance();
                card.setSeed(name.hashCode());
                if (!card.initialize(player, table.data)) {
                    neverDrawn.add(name);
                    continue;
                }
                TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
                card.serialize(out);
                TheorycraftCard copy = entry.getValue().getDeclaredConstructor().newInstance();
                copy.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
                String text = card.getLocalizedName() + card.getLocalizedText();
                helper.assertValueEqual(copy.getLocalizedName() + copy.getLocalizedText(), text, name + " after loading");
                helper.assertFalse(text.contains("card.") || text.contains("tc.") || text.contains("%"), name + " has its texts: " + text);
                ItemStack[] items = card.getRequiredItems();
                if (items != null) {
                    helper.assertValueEqual(card.getRequiredItemsConsumed().length, items.length, name + " consumes");
                    for (ItemStack item : items) {
                        helper.assertFalse(item.isEmpty(), name + " asks for something");
                        player.getInventory().add(item.copy());
                        helper.assertTrue(InventoryUtils.consumePlayerItem(player, item, true), name + " takes " + item);
                    }
                }
                Map<String, Integer> before = Map.copyOf(table.data.categoryTotals);
                int bonus = table.data.bonusDraws;
                helper.assertTrue(card.activate(player, table.data), name + " can be played");
                helper.assertTrue(!before.equals(table.data.categoryTotals) || table.data.bonusDraws > bonus, name + " does something");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(name, e);
            }
        }
        helper.assertValueEqual(neverDrawn, List.of(), "never drawn");
        helper.succeed();
    }

    private static void finishTheory(GameTestHelper helper) {
        ServerPlayer player = novice(helper);
        TileResearchTable table = researchTable(helper);
        table.startNewTheory(player, Set.of());
        helper.assertValueEqual(table.data.inspirationStart, 5, "inspiration of a novice");
        helper.assertValueEqual(table.data.getAvailableCategories(player), List.of("BASICS"), "categories of a novice");
        table.data.penaltyStart = 1;
        table.data.categoryTotals.putAll(Map.of("BASICS", 50, "ALCHEMY", 100, "INFUSION", 25, "GOLEMANCY", 1));
        table.finishTheory(player);
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        helper.assertValueEqual(knowledge.getKnowledge(KnowledgeType.THEORY, "ALCHEMY"), 1, "a whole theory");
        helper.assertValueEqual(knowledge.getKnowledgeRaw(KnowledgeType.THEORY, "BASICS"), 16, "half a theory");
        helper.assertValueEqual(knowledge.getKnowledgeRaw(KnowledgeType.THEORY, "INFUSION"), 5, "a quarter with the penalty");
        helper.assertValueEqual(knowledge.getKnowledgeRaw(KnowledgeType.THEORY, "GOLEMANCY"), 1, "at least one point");
        helper.succeed();
    }
}
