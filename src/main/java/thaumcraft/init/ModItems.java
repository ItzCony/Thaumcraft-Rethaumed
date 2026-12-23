package thaumcraft.init;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.common.blocks.basic.BlockBannerTCItem;
import thaumcraft.common.blocks.devices.BlockJarBrain;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.blocks.essentia.BlockJarItem;
import thaumcraft.common.entities.construct.ItemTurretPlacer;
import thaumcraft.common.golems.ItemGolemBell;
import thaumcraft.common.golems.ItemGolemPlacer;
import thaumcraft.common.golems.seals.ItemSealPlacer;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.items.armor.ItemBootsTraveller;
import thaumcraft.common.items.armor.ItemCultistRobeArmor;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.items.armor.ItemGoggles;
import thaumcraft.common.items.armor.ItemRobeArmor;
import thaumcraft.common.items.armor.ItemVoidArmor;
import thaumcraft.common.items.armor.ItemVoidRobeArmor;
import thaumcraft.common.items.baubles.ItemAmuletVis;
import thaumcraft.common.items.baubles.ItemBauble;
import thaumcraft.common.items.baubles.ItemVerdantCharm;
import thaumcraft.common.items.baubles.ItemVoidseerCharm;
import thaumcraft.common.items.casters.ItemCaster;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.casters.ItemFocusPouch;
import thaumcraft.common.items.consumables.ItemAlumentum;
import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.common.items.consumables.ItemBottleTaint;
import thaumcraft.common.items.consumables.ItemCausalityCollapser;
import thaumcraft.common.items.consumables.ItemLabel;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.common.items.consumables.ItemSanitySoap;
import thaumcraft.common.items.consumables.ItemZombieBrain;
import thaumcraft.common.items.curios.ItemCelestialNotes;
import thaumcraft.common.items.curios.ItemCurio;
import thaumcraft.common.items.curios.ItemLootBag;
import thaumcraft.common.items.curios.ItemPechWand;
import thaumcraft.common.items.curios.ItemPrimordialPearl;
import thaumcraft.common.items.curios.ItemThaumonomicon;
import thaumcraft.common.items.misc.ItemCreativeFluxSponge;
import thaumcraft.common.items.resources.ItemCrystalEssence;
import thaumcraft.common.items.resources.ItemMagicDust;
import thaumcraft.common.items.tools.ItemCrimsonBlade;
import thaumcraft.common.items.tools.ItemElementalAxe;
import thaumcraft.common.items.tools.ItemElementalHoe;
import thaumcraft.common.items.tools.ItemElementalPickaxe;
import thaumcraft.common.items.tools.ItemElementalShovel;
import thaumcraft.common.items.tools.ItemElementalSword;
import thaumcraft.common.items.tools.ItemGrappleGun;
import thaumcraft.common.items.tools.ItemHandMirror;
import thaumcraft.common.items.tools.ItemPrimalCrusher;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.items.tools.ItemScribingTools;
import thaumcraft.common.items.tools.ItemThaumometer;
import thaumcraft.common.items.tools.ItemVoidAxe;
import thaumcraft.common.items.tools.ItemVoidHoe;
import thaumcraft.common.items.tools.ItemVoidPickaxe;
import thaumcraft.common.items.tools.ItemVoidShovel;
import thaumcraft.common.items.tools.ItemVoidSword;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;

/** Port of 1.12.2 ConfigItems / ItemsTC. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Thaumcraft.MODID);

    // 1.12.2 registered every block (with its ItemBlock) before the items, so block items come first in the tab.
    static {
        for (DeferredHolder<Block, ? extends Block> block : ModBlocks.BLOCKS.getEntries()) {
            if (ModBlocks.hasItem(block)) {
                if (block == ModBlocks.JAR_NORMAL || block == ModBlocks.JAR_VOID) {
                    ITEMS.registerItem(block.getId().getPath(), p -> new BlockJarItem(block.get(), p), Item.Properties::useBlockDescriptionPrefix);
                } else if (block == ModBlocks.MIRROR || block == ModBlocks.MIRROR_ESSENTIA) {
                    ITEMS.registerItem(block.getId().getPath(), p -> new BlockMirror.Item(block.get(), p), p -> p.useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON));
                } else if (block == ModBlocks.BANNER_CRIMSON_CULT || ModBlocks.BANNERS.containsValue(block)) {
                ITEMS.registerItem(block.getId().getPath(), p -> new BlockBannerTCItem(block.get(), p), Item.Properties::useBlockDescriptionPrefix);
            } else if (block == ModBlocks.JAR_BRAIN) {
                    ITEMS.registerItem(block.getId().getPath(), p -> new BlockJarBrain.Item(block.get(), p), Item.Properties::useBlockDescriptionPrefix);
                } else {
                    ITEMS.registerSimpleBlockItem(block);
                }
            }
        }
    }

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber");
    public static final DeferredItem<Item> QUICKSILVER = ITEMS.registerSimpleItem("quicksilver");
    public static final DeferredItem<Item> INGOT_THAUMIUM = ITEMS.registerSimpleItem("ingot_thaumium");
    public static final DeferredItem<Item> INGOT_VOID = ITEMS.registerSimpleItem("ingot_void");
    public static final DeferredItem<Item> INGOT_BRASS = ITEMS.registerSimpleItem("ingot_brass");
    public static final DeferredItem<Item> NUGGET_IRON = ITEMS.registerSimpleItem("nugget_iron");
    public static final DeferredItem<Item> NUGGET_COPPER = ITEMS.registerSimpleItem("nugget_copper");
    public static final DeferredItem<Item> NUGGET_TIN = ITEMS.registerSimpleItem("nugget_tin");
    public static final DeferredItem<Item> NUGGET_SILVER = ITEMS.registerSimpleItem("nugget_silver");
    public static final DeferredItem<Item> NUGGET_LEAD = ITEMS.registerSimpleItem("nugget_lead");
    public static final DeferredItem<Item> NUGGET_QUICKSILVER = ITEMS.registerSimpleItem("nugget_quicksilver");
    public static final DeferredItem<Item> NUGGET_THAUMIUM = ITEMS.registerSimpleItem("nugget_thaumium");
    public static final DeferredItem<Item> NUGGET_VOID = ITEMS.registerSimpleItem("nugget_void");
    public static final DeferredItem<Item> NUGGET_BRASS = ITEMS.registerSimpleItem("nugget_brass");
    public static final DeferredItem<Item> NUGGET_QUARTZ = ITEMS.registerSimpleItem("nugget_quartz");
    public static final DeferredItem<Item> RARE_EARTH = ITEMS.registerSimpleItem("rare_earth");
    public static final DeferredItem<Item> CLUSTER_IRON = ITEMS.registerSimpleItem("cluster_iron");
    public static final DeferredItem<Item> CLUSTER_GOLD = ITEMS.registerSimpleItem("cluster_gold");
    public static final DeferredItem<Item> CLUSTER_COPPER = ITEMS.registerSimpleItem("cluster_copper");
    public static final DeferredItem<Item> CLUSTER_TIN = ITEMS.registerSimpleItem("cluster_tin");
    public static final DeferredItem<Item> CLUSTER_SILVER = ITEMS.registerSimpleItem("cluster_silver");
    public static final DeferredItem<Item> CLUSTER_LEAD = ITEMS.registerSimpleItem("cluster_lead");
    public static final DeferredItem<Item> CLUSTER_CINNABAR = ITEMS.registerSimpleItem("cluster_cinnabar");
    public static final DeferredItem<Item> CLUSTER_QUARTZ = ITEMS.registerSimpleItem("cluster_quartz");
    public static final DeferredItem<Item> FABRIC = ITEMS.registerSimpleItem("fabric");
    public static final DeferredItem<Item> VIS_RESONATOR = ITEMS.registerSimpleItem("vis_resonator");
    public static final DeferredItem<Item> TALLOW = ITEMS.registerSimpleItem("tallow");
    public static final DeferredItem<Item> MECHANISM_SIMPLE = ITEMS.registerSimpleItem("mechanism_simple");
    public static final DeferredItem<Item> MECHANISM_COMPLEX = ITEMS.registerSimpleItem("mechanism_complex");
    public static final DeferredItem<Item> PLATE_BRASS = ITEMS.registerSimpleItem("plate_brass");
    public static final DeferredItem<Item> PLATE_IRON = ITEMS.registerSimpleItem("plate_iron");
    public static final DeferredItem<Item> PLATE_THAUMIUM = ITEMS.registerSimpleItem("plate_thaumium");
    public static final DeferredItem<Item> PLATE_VOID = ITEMS.registerSimpleItem("plate_void");
    public static final DeferredItem<Item> FILTER = ITEMS.registerSimpleItem("filter");
    public static final DeferredItem<Item> MORPHIC_RESONATOR = ITEMS.registerSimpleItem("morphic_resonator");
    /** Salis Mundus; its transmutations are the {@link thaumcraft.api.crafting.IDustTrigger}s from ModDustTriggers. */
    public static final DeferredItem<ItemMagicDust> SALIS_MUNDUS = ITEMS.registerItem("salis_mundus", ItemMagicDust::new, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> MIRRORED_GLASS = ITEMS.registerSimpleItem("mirrored_glass");
    public static final DeferredItem<Item> VOID_SEED = ITEMS.registerSimpleItem("void_seed");
    public static final DeferredItem<Item> MIND_CLOCKWORK = ITEMS.registerSimpleItem("mind_clockwork");
    public static final DeferredItem<Item> MIND_BIOTHAUMIC = ITEMS.registerSimpleItem("mind_biothaumic");
    public static final DeferredItem<Item> MODULE_VISION = ITEMS.registerSimpleItem("module_vision");
    public static final DeferredItem<Item> MODULE_AGGRESSION = ITEMS.registerSimpleItem("module_aggression");
    public static final DeferredItem<ItemCrystalEssence> CRYSTAL_ESSENCE = ITEMS.registerItem("crystal_essence", ItemCrystalEssence::new);
    public static final DeferredItem<Item> JAR_BRACE = ITEMS.registerSimpleItem("jar_brace");
    public static final DeferredItem<ItemSealPlacer> SEAL_BLANK = ITEMS.registerItem("seal_blank", p -> new ItemSealPlacer(null, p));
    /** By the order of 1.12, in which they came after the blank one. */
    public static final List<DeferredItem<ItemSealPlacer>> SEALS = SealHandler.getRegisteredSeals().stream()
            .map(key -> ITEMS.registerItem("seal_" + key.substring(key.indexOf(':') + 1), p -> new ItemSealPlacer(key, p))).toList();
    public static final DeferredItem<ItemGolemPlacer> GOLEM = ITEMS.registerItem("golem", ItemGolemPlacer::new);
    public static final DeferredItem<ItemGolemBell> GOLEM_BELL = ITEMS.registerItem("golem_bell", ItemGolemBell::new, p -> p.stacksTo(1));
    /** 1.12 ItemTurretPlacer, one item with three damage values. */
    public static final DeferredItem<ItemTurretPlacer> TURRET_BASIC = ITEMS.registerItem("turret_basic", p -> new ItemTurretPlacer(ModEntities.TURRET_BASIC, p));
    public static final DeferredItem<ItemTurretPlacer> TURRET_ADVANCED = ITEMS.registerItem("turret_advanced", p -> new ItemTurretPlacer(ModEntities.TURRET_ADVANCED, p));
    public static final DeferredItem<ItemTurretPlacer> TURRET_BORE = ITEMS.registerItem("turret_bore", p -> new ItemTurretPlacer(ModEntities.ARCANE_BORE, p));
    public static final DeferredItem<ItemGrappleGun> GRAPPLE_GUN = ITEMS.registerItem("grapple_gun", ItemGrappleGun::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GRAPPLE_GUN_TIP = ITEMS.registerSimpleItem("grapple_gun_tip");
    public static final DeferredItem<Item> GRAPPLE_GUN_SPOOL = ITEMS.registerSimpleItem("grapple_gun_spool");

    public static final DeferredItem<ItemAlumentum> ALUMENTUM = ITEMS.registerItem("alumentum", ItemAlumentum::new);
    public static final DeferredItem<ItemPhial> PHIAL = ITEMS.registerItem("phial", ItemPhial::new);
    public static final DeferredItem<ItemLabel> LABEL = ITEMS.registerItem("label", ItemLabel::new);

    public static final DeferredItem<ItemThaumometer> THAUMOMETER = ITEMS.registerItem("thaumometer", ItemThaumometer::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemThaumonomicon> THAUMONOMICON = ITEMS.registerItem("thaumonomicon",
            p -> new ItemThaumonomicon(p, false), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    /** 1.12 damage value 1, only shown with a config option. */
    public static final DeferredItem<ItemThaumonomicon> THAUMONOMICON_CHEAT = ITEMS.registerItem("thaumonomicon_cheat",
            p -> new ItemThaumonomicon(p, true), p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<ItemCaster> CASTER_BASIC = ITEMS.registerItem("caster_basic", ItemCaster::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemFocus> FOCUS_1 = ITEMS.registerItem("focus_1", p -> new ItemFocus(p, 15), p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemFocus> FOCUS_2 = ITEMS.registerItem("focus_2", p -> new ItemFocus(p, 25), p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemFocus> FOCUS_3 = ITEMS.registerItem("focus_3", p -> new ItemFocus(p, 50), p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemFocusPouch> FOCUS_POUCH = ITEMS.registerItem("focus_pouch", ItemFocusPouch::new, p -> p.rarity(Rarity.UNCOMMON));

    /** 1.12 oredict "nuggetMeat": the bonus of an infernal furnace that smelts meat. */
    public static final TagKey<Item> NUGGET_MEAT = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "nuggets/meat"));
    public static final DeferredItem<Item> CHUNK_BEEF = chunk("beef");
    public static final DeferredItem<Item> CHUNK_CHICKEN = chunk("chicken");
    public static final DeferredItem<Item> CHUNK_PORK = chunk("pork");
    public static final DeferredItem<Item> CHUNK_FISH = chunk("fish");
    public static final DeferredItem<Item> CHUNK_RABBIT = chunk("rabbit");
    public static final DeferredItem<Item> CHUNK_MUTTON = chunk("mutton");
    public static final DeferredItem<Item> TRIPLE_MEAT_TREAT = ITEMS.registerSimpleItem("triple_meat_treat", p -> p
            .food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).alwaysEdible().build(), Consumables.defaultFood()
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 0.66F)).build()));

    /** 1.12 ItemChunksEdible: eaten in half a second. */
    private static DeferredItem<Item> chunk(String meat) {
        return ITEMS.registerSimpleItem("chunk_" + meat, p -> p.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.3F).build(),
                Consumables.defaultFood().consumeSeconds(0.5F).build()));
    }

    public static final DeferredItem<ItemPechWand> PECH_WAND = ITEMS.registerItem("pech_wand", ItemPechWand::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemBottleTaint> BOTTLE_TAINT = ITEMS.registerItem("bottle_taint", ItemBottleTaint::new);
    public static final DeferredItem<ItemBathSalts> BATH_SALTS = ITEMS.registerItem("bath_salts", ItemBathSalts::new);
    public static final DeferredItem<ItemSanitySoap> SANITY_SOAP = ITEMS.registerItem("sanity_soap", ItemSanitySoap::new);
    /** 1.12 filled universal buckets of Forge. */
    public static final DeferredItem<BucketItem> BUCKET_PURE = ITEMS.registerItem("bucket_pure",
            p -> new BucketItem(ModFluids.PURIFYING_FLUID.get(), p), p -> p.stacksTo(1).craftRemainder(Items.BUCKET));
    public static final DeferredItem<BucketItem> BUCKET_DEATH = ITEMS.registerItem("bucket_death",
            p -> new BucketItem(ModFluids.LIQUID_DEATH.get(), p), p -> p.stacksTo(1).craftRemainder(Items.BUCKET));
    public static final DeferredItem<ItemZombieBrain> BRAIN = ITEMS.registerItem("brain", ItemZombieBrain::new, p -> p
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.2F).build(), Consumables.defaultFood()
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 30, 0), 0.8F)).build()));
    public static final DeferredItem<ItemHandMirror> HAND_MIRROR = ITEMS.registerItem("hand_mirror", ItemHandMirror::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemResonator> RESONATOR = ITEMS.registerItem("resonator", ItemResonator::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));

    /** Shows the warp of whoever holds it: see HudHandler. */
    public static final DeferredItem<Item> SANITY_CHECKER = ITEMS.registerSimpleItem("sanity_checker", p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<ItemCurio> CURIO_ARCANE = curio("arcane", "AUROMANCY", false);
    public static final DeferredItem<ItemCurio> CURIO_PRESERVED = curio("preserved", "ALCHEMY", false);
    public static final DeferredItem<ItemCurio> CURIO_ANCIENT = curio("ancient", "GOLEMANCY", false);
    public static final DeferredItem<ItemCurio> CURIO_ELDRITCH = curio("eldritch", "ELDRITCH", true);
    public static final DeferredItem<ItemCurio> CURIO_KNOWLEDGE = curio("knowledge", "INFUSION", false);
    public static final DeferredItem<ItemCurio> CURIO_TWISTED = curio("twisted", "ARTIFICE", false);
    public static final DeferredItem<ItemCurio> CURIO_RITES = curio("rites", "ELDRITCH", true);

    public static final DeferredItem<ItemLootBag> LOOT_BAG_COMMON = lootBag("common", 0, Rarity.COMMON);
    public static final DeferredItem<ItemLootBag> LOOT_BAG_UNCOMMON = lootBag("uncommon", 1, Rarity.UNCOMMON);
    public static final DeferredItem<ItemLootBag> LOOT_BAG_RARE = lootBag("rare", 2, Rarity.RARE);
    /** 1.12: one item with the damage values 0 to 7. */
    public static final DeferredItem<ItemPrimordialPearl> PRIMORDIAL_PEARL = ITEMS.registerItem("primordial_pearl", ItemPrimordialPearl::new,
            p -> p.durability(ItemPrimordialPearl.USES).setNoCombineRepair().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemBootsTraveller> TRAVELLER_BOOTS = ITEMS.registerItem("traveller_boots", ItemBootsTraveller::new,
            p -> p.humanoidArmor(ItemBootsTraveller.MATERIAL, ArmorType.BOOTS).durability(350).rarity(Rarity.RARE));

    public static final DeferredItem<ItemCausalityCollapser> CAUSALITY_COLLAPSER = ITEMS.registerItem("causality_collapser",
            ItemCausalityCollapser::new, p -> p.stacksTo(16));
    public static final DeferredItem<ItemCreativeFluxSponge> CREATIVE_FLUX_SPONGE = ITEMS.registerItem("creative_flux_sponge",
            ItemCreativeFluxSponge::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));

    // ---- gear; the numbers make up for how 1.12 ItemAxe and ItemHoe left out the damage of the material
    public static final DeferredItem<AxeItem> THAUMIUM_AXE = ITEMS.registerItem("thaumium_axe",
            p -> new AxeItem(ThaumcraftMaterials.TOOLMAT_THAUMIUM, 5.5F, -3.0F, p));
    public static final DeferredItem<Item> THAUMIUM_SWORD = ITEMS.registerItem("thaumium_sword",
            p -> new Item(p.sword(ThaumcraftMaterials.TOOLMAT_THAUMIUM, 3.0F, -2.4F)));
    public static final DeferredItem<ShovelItem> THAUMIUM_SHOVEL = ITEMS.registerItem("thaumium_shovel",
            p -> new ShovelItem(ThaumcraftMaterials.TOOLMAT_THAUMIUM, 1.5F, -3.0F, p));
    public static final DeferredItem<Item> THAUMIUM_PICK = ITEMS.registerItem("thaumium_pick",
            p -> new Item(p.pickaxe(ThaumcraftMaterials.TOOLMAT_THAUMIUM, 1.0F, -2.8F)));
    public static final DeferredItem<HoeItem> THAUMIUM_HOE = ITEMS.registerItem("thaumium_hoe",
            p -> new HoeItem(ThaumcraftMaterials.TOOLMAT_THAUMIUM, -2.5F, -0.5F, p));
    public static final DeferredItem<ItemVoidAxe> VOID_AXE = ITEMS.registerItem("void_axe", ItemVoidAxe::new);
    public static final DeferredItem<ItemVoidSword> VOID_SWORD = ITEMS.registerItem("void_sword", ItemVoidSword::new);
    public static final DeferredItem<ItemCrimsonBlade> CRIMSON_BLADE = ITEMS.registerItem("crimson_blade",
            p -> new ItemCrimsonBlade(p.rarity(Rarity.EPIC)));
    public static final DeferredItem<ItemVoidShovel> VOID_SHOVEL = ITEMS.registerItem("void_shovel", ItemVoidShovel::new);
    public static final DeferredItem<ItemVoidPickaxe> VOID_PICK = ITEMS.registerItem("void_pick", ItemVoidPickaxe::new);
    public static final DeferredItem<ItemVoidHoe> VOID_HOE = ITEMS.registerItem("void_hoe", ItemVoidHoe::new);
    public static final DeferredItem<ItemElementalAxe> ELEMENTAL_AXE = ITEMS.registerItem("elemental_axe", ItemElementalAxe::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemElementalSword> ELEMENTAL_SWORD = ITEMS.registerItem("elemental_sword", ItemElementalSword::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemElementalShovel> ELEMENTAL_SHOVEL = ITEMS.registerItem("elemental_shovel", ItemElementalShovel::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemElementalPickaxe> ELEMENTAL_PICK = ITEMS.registerItem("elemental_pick", ItemElementalPickaxe::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemElementalHoe> ELEMENTAL_HOE = ITEMS.registerItem("elemental_hoe", ItemElementalHoe::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemPrimalCrusher> PRIMAL_CRUSHER = ITEMS.registerItem("primal_crusher", ItemPrimalCrusher::new);
    /** Only seen in the Thaumonomicon, where any item with that enchantment will do. */
    public static final DeferredItem<Item> ENCHANTED_PLACEHOLDER = ITEMS.registerSimpleItem("enchanted_placeholder",
            p -> p.stacksTo(1).rarity(Rarity.RARE).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.thaumcraft.enchanted_placeholder.text")
                            .withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_AQUA)))));

    /** 1.12 getSubItems: in the creative tab, and made on the altar, tools have these; not when they come from a command. */
    static ItemStack infused(ItemStack stack) {
        if (stack.is(ELEMENTAL_AXE)) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.BURROWING, 1);
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.COLLECTOR, 1);
        } else if (stack.is(ELEMENTAL_PICK)) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.REFINING, 1);
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.SOUNDING, 2);
        } else if (stack.is(ELEMENTAL_SWORD)) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.ARCING, 2);
        } else if (stack.is(ELEMENTAL_SHOVEL)) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.DESTRUCTIVE, 1);
        } else if (stack.is(PRIMAL_CRUSHER)) {
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.DESTRUCTIVE, 1);
            EnumInfusionEnchantment.addInfusionEnchantment(stack, EnumInfusionEnchantment.REFINING, 1);
        }
        return stack;
    }

    public static final DeferredItem<ItemGoggles> GOGGLES = ITEMS.registerItem("goggles", ItemGoggles::new);
    public static final DeferredItem<Item> THAUMIUM_HELM = thaumiumArmor("helm", ArmorType.HELMET);
    public static final DeferredItem<Item> THAUMIUM_CHEST = thaumiumArmor("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> THAUMIUM_LEGS = thaumiumArmor("legs", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> THAUMIUM_BOOTS = thaumiumArmor("boots", ArmorType.BOOTS);
    public static final DeferredItem<ItemRobeArmor> CLOTH_CHEST = robe("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<ItemRobeArmor> CLOTH_LEGS = robe("legs", ArmorType.LEGGINGS);
    public static final DeferredItem<ItemRobeArmor> CLOTH_BOOTS = robe("boots", ArmorType.BOOTS);
    public static final DeferredItem<ItemVoidArmor> VOID_HELM = voidArmor("helm", ArmorType.HELMET);
    public static final DeferredItem<ItemVoidArmor> VOID_CHEST = voidArmor("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<ItemVoidArmor> VOID_LEGS = voidArmor("legs", ArmorType.LEGGINGS);
    public static final DeferredItem<ItemVoidArmor> VOID_BOOTS = voidArmor("boots", ArmorType.BOOTS);

    private static DeferredItem<Item> thaumiumArmor(String piece, ArmorType type) {
        return ITEMS.registerSimpleItem("thaumium_" + piece, p -> p.humanoidArmor(ThaumcraftMaterials.ARMORMAT_THAUMIUM, type).rarity(Rarity.UNCOMMON));
    }

    private static DeferredItem<ItemRobeArmor> robe(String piece, ArmorType type) {
        return ITEMS.registerItem("cloth_" + piece, p -> new ItemRobeArmor(p.rarity(Rarity.UNCOMMON), type));
    }

    public static final DeferredItem<ItemFortressArmor> FORTRESS_HELM = fortressArmor("helm", ArmorType.HELMET);
    public static final DeferredItem<ItemFortressArmor> FORTRESS_CHEST = fortressArmor("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<ItemFortressArmor> FORTRESS_LEGS = fortressArmor("legs", ArmorType.LEGGINGS);
    public static final DeferredItem<ItemVoidRobeArmor> VOID_ROBE_HELM = voidRobe("helm", ArmorType.HELMET);
    public static final DeferredItem<ItemVoidRobeArmor> VOID_ROBE_CHEST = voidRobe("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<ItemVoidRobeArmor> VOID_ROBE_LEGS = voidRobe("legs", ArmorType.LEGGINGS);

    private static DeferredItem<ItemFortressArmor> fortressArmor(String piece, ArmorType type) {
        return ITEMS.registerItem("fortress_" + piece, p -> new ItemFortressArmor(p.rarity(Rarity.RARE), type));
    }

    public static final DeferredItem<ItemCultistRobeArmor> CRIMSON_BOOTS = ITEMS.registerItem("crimson_boots",
            p -> new ItemCultistRobeArmor(p.rarity(Rarity.UNCOMMON), ThaumcraftMaterials.ARMORMAT_CULTIST_BOOTS, ArmorType.BOOTS));
    public static final DeferredItem<Item> CRIMSON_PLATE_HELM = cultistArmor("plate_helm", ArmorType.HELMET);
    public static final DeferredItem<Item> CRIMSON_PLATE_CHEST = cultistArmor("plate_chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> CRIMSON_PLATE_LEGS = cultistArmor("plate_legs", ArmorType.LEGGINGS);
    public static final DeferredItem<ItemCultistRobeArmor> CRIMSON_ROBE_HELM = cultistRobe("helm", ArmorType.HELMET);
    public static final DeferredItem<ItemCultistRobeArmor> CRIMSON_ROBE_CHEST = cultistRobe("chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<ItemCultistRobeArmor> CRIMSON_ROBE_LEGS = cultistRobe("legs", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> CRIMSON_PRAETOR_HELM = cultistArmor("praetor_helm", ArmorType.HELMET);
    public static final DeferredItem<Item> CRIMSON_PRAETOR_CHEST = cultistArmor("praetor_chest", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> CRIMSON_PRAETOR_LEGS = cultistArmor("praetor_legs", ArmorType.LEGGINGS);

    private static DeferredItem<Item> cultistArmor(String piece, ArmorType type) {
        boolean praetor = piece.startsWith("praetor");
        return ITEMS.registerSimpleItem("crimson_" + piece, p -> p.rarity(praetor ? Rarity.RARE : Rarity.UNCOMMON)
                .humanoidArmor(praetor ? ThaumcraftMaterials.ARMORMAT_CULTIST_LEADER : ThaumcraftMaterials.ARMORMAT_CULTIST_PLATE, type));
    }

    private static DeferredItem<ItemCultistRobeArmor> cultistRobe(String piece, ArmorType type) {
        return ITEMS.registerItem("crimson_robe_" + piece,
                p -> new ItemCultistRobeArmor(p.rarity(Rarity.UNCOMMON), ThaumcraftMaterials.ARMORMAT_CULTIST_ROBE, type));
    }

    private static DeferredItem<ItemVoidRobeArmor> voidRobe(String piece, ArmorType type) {
        return ITEMS.registerItem("void_robe_" + piece, p -> new ItemVoidRobeArmor(p.rarity(Rarity.EPIC), type));
    }

    /** 1.12 amulet_vis:0, moves vis slowly. */
    public static final DeferredItem<ItemAmuletVis> AMULET_VIS_FOUND = ITEMS.registerItem("amulet_vis_found", p -> new ItemAmuletVis(p, 40), p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemAmuletVis> AMULET_VIS_CRAFTED = ITEMS.registerItem("amulet_vis_crafted", p -> new ItemAmuletVis(p, 5), p -> p.rarity(Rarity.RARE));
    // 1.12 baubles:0 to 6
    public static final DeferredItem<ItemBauble> AMULET_MUNDANE = bauble("amulet_mundane", BaubleType.AMULET, Rarity.COMMON);
    public static final DeferredItem<ItemBauble> RING_MUNDANE = bauble("ring_mundane", BaubleType.RING, Rarity.COMMON);
    public static final DeferredItem<ItemBauble> GIRDLE_MUNDANE = bauble("girdle_mundane", BaubleType.BELT, Rarity.COMMON);
    public static final DeferredItem<ItemBauble> RING_APPRENTICE = ITEMS.registerItem("ring_apprentice", p -> new ItemBauble(p, BaubleType.RING, 5), p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemBauble> AMULET_FANCY = bauble("amulet_fancy", BaubleType.AMULET, Rarity.UNCOMMON);
    public static final DeferredItem<ItemBauble> RING_FANCY = bauble("ring_fancy", BaubleType.RING, Rarity.UNCOMMON);
    public static final DeferredItem<ItemBauble> GIRDLE_FANCY = bauble("girdle_fancy", BaubleType.BELT, Rarity.UNCOMMON);
    public static final DeferredItem<ItemVerdantCharm> VERDANT_CHARM = ITEMS.registerItem("verdant_charm", ItemVerdantCharm::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemBauble> CURIOSITY_BAND = bauble("curiosity_band", BaubleType.HEAD, Rarity.RARE);
    public static final DeferredItem<ItemVoidseerCharm> VOIDSEER_CHARM = ITEMS.registerItem("voidseer_charm", ItemVoidseerCharm::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<ItemBauble> CLOUD_RING = bauble("cloud_ring", BaubleType.RING, Rarity.RARE);
    public static final DeferredItem<ItemBauble> CHARM_UNDYING = bauble("charm_undying", BaubleType.CHARM, Rarity.RARE);

    private static DeferredItem<ItemBauble> bauble(String name, BaubleType type, Rarity rarity) {
        return ITEMS.registerItem(name, p -> new ItemBauble(p, type), p -> p.rarity(rarity));
    }

    private static DeferredItem<ItemVoidArmor> voidArmor(String piece, ArmorType type) {
        return ITEMS.registerItem("void_" + piece, p -> new ItemVoidArmor(p.rarity(Rarity.UNCOMMON), type));
    }

    private static DeferredItem<ItemLootBag> lootBag(String name, int rarity, Rarity colour) {
        return ITEMS.registerItem("loot_bag_" + name, p -> new ItemLootBag(rarity, p), p -> p.stacksTo(16).rarity(colour));
    }

    private static DeferredItem<ItemCurio> curio(String variant, String category, boolean forbidden) {
        return ITEMS.registerItem("curio_" + variant, p -> new ItemCurio(p, category, forbidden, variant.equals("rites")), p -> p.rarity(Rarity.UNCOMMON));
    }

    /** Needed to take notes and to work at the research table. */
    public static final DeferredItem<ItemScribingTools> SCRIBING_TOOLS = ITEMS.registerItem("scribing_tools", ItemScribingTools::new);
    /** By variant: sun, stars_1 (north) to stars_4 (east), moon_1 (full) to moon_8. */
    public static final Map<String, DeferredItem<ItemCelestialNotes>> CELESTIAL_NOTES = new LinkedHashMap<>();

    static {
        celestialNotes("sun");
        for (int i = 1; i <= 4; i++) celestialNotes("stars_" + i);
        for (int i = 1; i <= 8; i++) celestialNotes("moon_" + i);
    }

    private static void celestialNotes(String variant) {
        CELESTIAL_NOTES.put(variant, ITEMS.registerItem("celestial_notes_" + variant, p -> new ItemCelestialNotes(p, variant)));
    }

    // the eggs of 1.12 EntityRegistry.registerModEntity
    static {
        spawnEgg("brainy_zombie", ModEntities.BRAINY_ZOMBIE);
        spawnEgg("giant_brainy_zombie", ModEntities.GIANT_BRAINY_ZOMBIE);
        spawnEgg("wisp", ModEntities.WISP);
        spawnEgg("firebat", ModEntities.FIREBAT);
        spawnEgg("spellbat", ModEntities.SPELL_BAT);
        spawnEgg("pech", ModEntities.PECH);
        spawnEgg("mind_spider", ModEntities.MIND_SPIDER);
        spawnEgg("thaum_slime", ModEntities.THAUM_SLIME);
        spawnEgg("taint_crawler", ModEntities.TAINT_CRAWLER);
        spawnEgg("taintacle", ModEntities.TAINTACLE);
        spawnEgg("taint_swarm", ModEntities.TAINT_SWARM);
        spawnEgg("taint_seed", ModEntities.TAINT_SEED);
        spawnEgg("taint_seed_prime", ModEntities.TAINT_SEED_PRIME);
        spawnEgg("cultist_portal_greater", ModEntities.CULTIST_PORTAL_GREATER);
        spawnEgg("cultist_portal_lesser", ModEntities.CULTIST_PORTAL_LESSER);
        spawnEgg("cultist_leader", ModEntities.CULTIST_LEADER);
        spawnEgg("cultist_knight", ModEntities.CULTIST_KNIGHT);
        spawnEgg("cultist_cleric", ModEntities.CULTIST_CLERIC);
        spawnEgg("eldritch_warden", ModEntities.ELDRITCH_WARDEN);
        spawnEgg("eldritch_golem", ModEntities.ELDRITCH_GOLEM);
        spawnEgg("taintacle_giant", ModEntities.TAINTACLE_GIANT);
        spawnEgg("eldritch_guardian", ModEntities.ELDRITCH_GUARDIAN);
        spawnEgg("eldritch_crab", ModEntities.ELDRITCH_CRAB);
        spawnEgg("inhabited_zombie", ModEntities.INHABITED_ZOMBIE);
    }

    private static void spawnEgg(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        ITEMS.registerItem(name + "_spawn_egg", p -> new SpawnEggItem(p) {
            @Override
            public Component getName(ItemStack stack) {
                return Component.translatable("item.thaumcraft.spawn_egg", type.get().getDescription());
            }
        }, p -> p.spawnEgg(type.get()));
    }

    private ModItems() {}
}
