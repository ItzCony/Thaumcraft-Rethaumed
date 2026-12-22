package thaumcraft.init;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockJarBrain;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.blocks.essentia.BlockJarItem;
import thaumcraft.common.items.armor.ItemBootsTraveller;
import thaumcraft.common.items.casters.ItemCaster;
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
import thaumcraft.common.items.tools.ItemHandMirror;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.items.tools.ItemScribingTools;
import thaumcraft.common.items.tools.ItemThaumometer;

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
        spawnEgg("pech", ModEntities.PECH);
        spawnEgg("mind_spider", ModEntities.MIND_SPIDER);
        spawnEgg("thaum_slime", ModEntities.THAUM_SLIME);
        spawnEgg("taint_crawler", ModEntities.TAINT_CRAWLER);
        spawnEgg("taintacle", ModEntities.TAINTACLE);
        spawnEgg("taint_swarm", ModEntities.TAINT_SWARM);
        spawnEgg("taint_seed", ModEntities.TAINT_SEED);
        spawnEgg("taint_seed_prime", ModEntities.TAINT_SEED_PRIME);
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
