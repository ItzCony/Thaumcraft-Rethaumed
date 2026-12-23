package thaumcraft.init;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.api.research.IScanThing;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.api.research.theorycraft.AidBookshelf;
import thaumcraft.api.research.theorycraft.CardAnalyze;
import thaumcraft.api.research.theorycraft.CardBalance;
import thaumcraft.api.research.theorycraft.CardExperimentation;
import thaumcraft.api.research.theorycraft.CardInspired;
import thaumcraft.api.research.theorycraft.CardNotation;
import thaumcraft.api.research.theorycraft.CardPonder;
import thaumcraft.api.research.theorycraft.CardReject;
import thaumcraft.api.research.theorycraft.CardRethink;
import thaumcraft.api.research.theorycraft.CardStudy;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.api.research.theorycraft.TheorycraftManager;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.entities.monster.EntityBrainyZombie;
import thaumcraft.common.entities.monster.EntityEldritchCrab;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.monster.EntityFireBat;
import thaumcraft.common.entities.monster.EntityInhabitedZombie;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.entities.monster.boss.EntityThaumcraftBoss;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.research.ScanSky;
import thaumcraft.common.lib.research.theorycraft.AidBasicAlchemy;
import thaumcraft.common.lib.research.theorycraft.AidBasicArtifice;
import thaumcraft.common.lib.research.theorycraft.AidBasicAuromancy;
import thaumcraft.common.lib.research.theorycraft.AidBasicGolemancy;
import thaumcraft.common.lib.research.theorycraft.AidBasicInfusion;
import thaumcraft.common.lib.research.theorycraft.AidBeacon;
import thaumcraft.common.lib.research.theorycraft.AidBrainInAJar;
import thaumcraft.common.lib.research.theorycraft.AidEnchantmentTable;
import thaumcraft.common.lib.research.theorycraft.AidGlyphedStone;
import thaumcraft.common.lib.research.theorycraft.AidPortal;
import thaumcraft.common.lib.research.theorycraft.CardAwareness;
import thaumcraft.common.lib.research.theorycraft.CardBeacon;
import thaumcraft.common.lib.research.theorycraft.CardCalibrate;
import thaumcraft.common.lib.research.theorycraft.CardCelestial;
import thaumcraft.common.lib.research.theorycraft.CardChannel;
import thaumcraft.common.lib.research.theorycraft.CardConcentrate;
import thaumcraft.common.lib.research.theorycraft.CardCurio;
import thaumcraft.common.lib.research.theorycraft.CardDarkWhispers;
import thaumcraft.common.lib.research.theorycraft.CardEnchantment;
import thaumcraft.common.lib.research.theorycraft.CardFocus;
import thaumcraft.common.lib.research.theorycraft.CardGlyphs;
import thaumcraft.common.lib.research.theorycraft.CardInfuse;
import thaumcraft.common.lib.research.theorycraft.CardMeasure;
import thaumcraft.common.lib.research.theorycraft.CardMindOverMatter;
import thaumcraft.common.lib.research.theorycraft.CardPortal;
import thaumcraft.common.lib.research.theorycraft.CardReactions;
import thaumcraft.common.lib.research.theorycraft.CardRealization;
import thaumcraft.common.lib.research.theorycraft.CardRevelation;
import thaumcraft.common.lib.research.theorycraft.CardScripting;
import thaumcraft.common.lib.research.theorycraft.CardSculpting;
import thaumcraft.common.lib.research.theorycraft.CardSpellbinding;
import thaumcraft.common.lib.research.theorycraft.CardSynergy;
import thaumcraft.common.lib.research.theorycraft.CardSynthesis;
import thaumcraft.common.lib.research.theorycraft.CardTinker;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 ConfigResearch: the Thaumonomicon's tabs and what the Thaumometer recognises. */
public final class ModResearch {
    public static void init() {
        initTheorycraft();
        initCategories();
        initScannables();
    }

    private static void initCategories() {
        category("BASICS", null, texture("item/thaumonomicon_cheat"), 1, new AspectList().add(Aspect.PLANT, 5).add(Aspect.ORDER, 5)
                .add(Aspect.ENTROPY, 5).add(Aspect.AIR, 5).add(Aspect.FIRE, 5).add(Aspect.EARTH, 3).add(Aspect.WATER, 5));
        category("AUROMANCY", 2, new AspectList().add(Aspect.AURA, 20).add(Aspect.MAGIC, 20).add(Aspect.FLUX, 15)
                .add(Aspect.CRYSTAL, 5).add(Aspect.COLD, 5).add(Aspect.AIR, 5));
        category("ALCHEMY", 3, new AspectList().add(Aspect.ALCHEMY, 30).add(Aspect.FLUX, 10).add(Aspect.MAGIC, 10)
                .add(Aspect.LIFE, 5).add(Aspect.AVERSION, 5).add(Aspect.DESIRE, 5).add(Aspect.WATER, 5));
        category("ARTIFICE", 4, new AspectList().add(Aspect.MECHANISM, 10).add(Aspect.CRAFT, 10).add(Aspect.METAL, 10)
                .add(Aspect.TOOL, 10).add(Aspect.ENERGY, 10).add(Aspect.LIGHT, 5).add(Aspect.FLIGHT, 5).add(Aspect.TRAP, 5).add(Aspect.FIRE, 5));
        category("INFUSION", 7, new AspectList().add(Aspect.MAGIC, 30).add(Aspect.PROTECT, 10).add(Aspect.TOOL, 10)
                .add(Aspect.FLUX, 5).add(Aspect.CRAFT, 5).add(Aspect.SOUL, 5).add(Aspect.EARTH, 3));
        category("GOLEMANCY", 5, new AspectList().add(Aspect.MAN, 20).add(Aspect.MOTION, 10).add(Aspect.MIND, 10)
                .add(Aspect.MECHANISM, 10).add(Aspect.EXCHANGE, 5).add(Aspect.SENSES, 5).add(Aspect.BEAST, 5).add(Aspect.ORDER, 5));
        category("ELDRITCH", 6, new AspectList().add(Aspect.ELDRITCH, 20).add(Aspect.DARKNESS, 10).add(Aspect.MAGIC, 5)
                .add(Aspect.MIND, 5).add(Aspect.VOID, 5).add(Aspect.DEATH, 5).add(Aspect.UNDEAD, 5).add(Aspect.ENTROPY, 5));
    }

    /** 1.12 ConfigResearch.initTheorycraft. It never registered CardDragonEgg, CardTruth and the aid of the dragon egg. */
    // AidBasicEldritch wanted a block that 1.12 never registered, so nobody ever found it
    private static void initTheorycraft() {
        List<ITheorycraftAid> aids = List.of(
                new AidBookshelf(), new AidGlyphedStone(), new AidPortal.AidPortalEnd(), new AidPortal.AidPortalNether(),
                new AidPortal.AidPortalCrimson(),
                new AidBasicAlchemy(), new AidBasicArtifice(), new AidBasicGolemancy(), new AidBasicInfusion(), new AidBasicAuromancy(), new AidEnchantmentTable(),
                new AidBeacon(), new AidBrainInAJar());
        aids.forEach(TheorycraftManager::registerAid);
        List<Class<? extends TheorycraftCard>> cards = List.of(
                CardStudy.class, CardAnalyze.class, CardBalance.class, CardNotation.class, CardPonder.class,
                CardRethink.class, CardReject.class, CardExperimentation.class, CardCurio.class, CardInspired.class,
                CardEnchantment.class, CardBeacon.class, CardCelestial.class, CardConcentrate.class, CardReactions.class,
                CardSynthesis.class, CardCalibrate.class, CardMindOverMatter.class, CardTinker.class, CardMeasure.class,
                CardChannel.class, CardInfuse.class, CardFocus.class, CardAwareness.class, CardSpellbinding.class,
                CardSculpting.class, CardScripting.class, CardSynergy.class, CardDarkWhispers.class, CardGlyphs.class,
                CardPortal.class, CardRevelation.class, CardRealization.class);
        cards.forEach(TheorycraftManager::registerCard);
    }

    private static void category(String key, int background, AspectList formula) {
        category(key, "UNLOCK" + key, texture("research/cat_" + key.toLowerCase(Locale.ROOT)), background, formula);
    }

    private static void category(String key, @Nullable String research, Identifier icon, int background, AspectList formula) {
        ResearchCategories.register(new ResearchCategory(key, research, formula, icon,
                texture("gui/gui_research_back_" + background), texture("gui/gui_research_back_over")));
    }

    private static Identifier texture(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/" + path + ".png");
    }

    private static void initScannables() {
        ScanningManager.addScannableThing(new ScanGeneric());
        ScanningManager.addScannableThing(ModResearch::enchantments);
        ScanningManager.addScannableThing(ModResearch::effects);
        ScanningManager.addScannableThing(new ScanSky());
        for (Aspect aspect : Aspect.aspects.values()) {
            ScanningManager.addScannableThing(new ScanAspect(aspect));
        }

        entity("f_toomuchflux", e -> e instanceof EntityFluxRift);
        entity("f_golem", e -> e instanceof AbstractGolem || e instanceof EntityOwnedConstruct);
        entity("!FluxRift", e -> e instanceof EntityFluxRift);
        entity("!Wisp", e -> e instanceof EntityWisp);
        entity("!Firebat", e -> e instanceof EntityFireBat);
        entity("!Pech", e -> e instanceof EntityPech);
        entity("!BrainyZombie", e -> e instanceof EntityBrainyZombie);
        entity("f_BRAIN", e -> e instanceof EntityBrainyZombie);
        entity("!ORMOB", e -> e instanceof IEldritchMob);
        entity("!ORBOSS", e -> e instanceof EntityThaumcraftBoss);
        entity("!CrimsonCultist", e -> e instanceof EntityCultist);
        entity("!EldritchCrab", e -> e instanceof EntityEldritchCrab || e instanceof EntityInhabitedZombie);
        entity("!EldritchGuardian", e -> e instanceof EntityEldritchGuardian);
        things("!Pechwand", ModItems.PECH_WAND);
        entity("!ThaumSlime", e -> e instanceof EntityThaumicSlime);
        entity("!TaintCrawler", e -> e instanceof EntityTaintCrawler);
        entity("!Taintacle", e -> e instanceof EntityTaintacle);
        entity("!TaintSeed", e -> e instanceof EntityTaintSeed);
        entity("!TaintSwarm", e -> e instanceof EntityTaintSwarm);
        entity("f_golem", e -> e instanceof AbstractGolem);
        entity("f_SPIDER", e -> e instanceof Spider);
        entity("f_BAT", e -> e instanceof Bat || e instanceof EntityFireBat);
        entity("f_FLY", e -> e instanceof Bat || e instanceof Parrot || e instanceof Ghast || e instanceof Blaze
                || e instanceof EntityFireBat || e instanceof EntityTaintSwarm || e instanceof EntityWisp);
        entity("f_TELEPORT", e -> e instanceof EnderMan);
        entity("f_arrow", e -> e instanceof AbstractArrow);
        entity("f_fireball", e -> e instanceof AbstractHurtingProjectile);
        entity("f_spit", e -> e instanceof LlamaSpit);

        ItemLike[] crystals = {ModBlocks.CRYSTAL_AER, ModBlocks.CRYSTAL_IGNIS, ModBlocks.CRYSTAL_AQUA, ModBlocks.CRYSTAL_TERRA,
                ModBlocks.CRYSTAL_ORDO, ModBlocks.CRYSTAL_PERDITIO, ModBlocks.CRYSTAL_VITIUM};
        things("!ORBLOCK1", ModBlocks.STONE_ANCIENT, ModBlocks.STONE_ANCIENT_TILE);
        things("!ORBLOCK2", ModBlocks.STONE_ELDRITCH_TILE);
        things("!ORBLOCK3", ModBlocks.STONE_ANCIENT_GLYPHED);
        things("ORE", ModBlocks.ORE_AMBER, ModBlocks.ORE_CINNABAR);
        things("ORE", crystals);
        things("!OREAMBER", ModBlocks.ORE_AMBER);
        things("!ORECINNABAR", ModBlocks.ORE_CINNABAR);
        things("!ORECRYSTAL", crystals);

        ItemLike[] wood = {ModBlocks.LOG_GREATWOOD, ModBlocks.LOG_SILVERWOOD, ModBlocks.SAPLING_GREATWOOD, ModBlocks.SAPLING_SILVERWOOD};
        things("PLANTS", wood);
        things("PLANTS", ModBlocks.CINDERPEARL, ModBlocks.SHIMMERLEAF, ModBlocks.VISHROOM);
        things("!PLANTWOOD", wood);
        things("!PLANTCINDERPEARL", ModBlocks.CINDERPEARL);
        things("!PLANTSHIMMERLEAF", ModBlocks.SHIMMERLEAF);
        things("!PLANTVISHROOM", ModBlocks.VISHROOM);

        things("!DRAGONBREATH", Items.DRAGON_BREATH);
        things("!TOTEMUNDYING", Items.TOTEM_OF_UNDYING);
        things("f_BRAIN", ModItems.BRAIN);
        things("PRIMPEARL", ModItems.PRIMORDIAL_PEARL);
        things("f_TELEPORT", Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_PORTAL_FRAME, Items.ENDER_PEARL);
        things("f_DISPENSER", Blocks.DISPENSER);
        things("f_arrow", Items.ARROW);
        things("f_VOIDSEED", ModItems.VOID_SEED);
        things("f_MATCLAY", Blocks.CLAY, Items.CLAY_BALL);
        tags("f_MATCLAY", "minecraft:terracotta");
        tags("f_MATIRON", "c:ores/iron", "c:ingots/iron", "c:storage_blocks/iron", "c:plates/iron");
        tags("f_MATBRASS", "c:ingots/brass", "c:storage_blocks/brass", "c:plates/brass");
        tags("f_MATTHAUMIUM", "c:ingots/thaumium", "c:storage_blocks/thaumium", "c:plates/thaumium");
        tags("f_MATVOID", "c:ingots/void", "c:storage_blocks/void", "c:plates/void");
    }

    /** 1.12 ScanEntity. */
    private static void entity(String key, Predicate<Entity> test) {
        ScanningManager.addScannableThing((player, obj) -> obj instanceof Entity entity && test.test(entity) ? List.of(key) : List.of());
    }

    /** 1.12 ScanBlock and ScanItem: the blocks where they stand, and everything as an item. */
    private static void things(String key, ItemLike... things) {
        ScanningManager.addScannableThing((player, obj) -> {
            Block block = obj instanceof BlockPos pos ? player.level().getBlockState(pos).getBlock() : null;
            Item item = ScanningManager.getItemFromParms(player, obj).getItem();
            for (ItemLike thing : things) {
                Item asItem = thing.asItem();
                if (block != null && thing == block || asItem == item && item != Items.AIR) {
                    return List.of(key);
                }
            }
            return List.of();
        });
    }

    /** 1.12 ScanOreDictionary. */
    private static void tags(String key, String... tags) {
        List<TagKey<Item>> keys = Arrays.stream(tags).map(t -> TagKey.create(Registries.ITEM, Identifier.parse(t))).toList();
        ScanningManager.addScannableThing((player, obj) -> {
            ItemStack stack = ScanningManager.getItemFromParms(player, obj);
            return keys.stream().anyMatch(stack::is) ? List.of(key) : List.of();
        });
    }

    /** 1.12 ScanEnchantment. */
    private static List<String> enchantments(Player player, @Nullable Object obj) {
        return EnchantmentHelper.getEnchantmentsForCrafting(ScanningManager.getItemFromParms(player, obj)).keySet().stream()
                .map(enchantment -> "!enchantment." + enchantment.getRegisteredName()).toList();
    }

    /** 1.12 ScanPotion: what a creature is under the effect of, or what a potion does. */
    private static List<String> effects(Player player, @Nullable Object obj) {
        Iterable<MobEffectInstance> effects = obj instanceof LivingEntity living ? living.getActiveEffects()
                : ScanningManager.getItemFromParms(player, obj).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects();
        List<String> keys = new ArrayList<>();
        effects.forEach(effect -> keys.add("!effect." + effect.getEffect().getRegisteredName()));
        return keys;
    }

    private static @Nullable AspectList aspects(Player player, @Nullable Object obj) {
        AspectList list = obj instanceof Entity entity && !(obj instanceof ItemEntity)
                ? AspectHelper.getEntityAspects(entity) : AspectHelper.getObjectAspects(ScanningManager.getItemFromParms(player, obj));
        return list == null || list.size() == 0 ? null : list;
    }

    /** 1.12 ScanGeneric: everything with aspects teaches something about the categories they belong to, once. */
    private static final class ScanGeneric implements IScanThing {
        @Override
        public List<String> getResearchKeys(Player player, @Nullable Object obj) {
            if (aspects(player, obj) == null) {
                return List.of();
            }
            return List.of("!" + (obj instanceof Entity entity && !(obj instanceof ItemEntity)
                    ? BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())
                    : BuiltInRegistries.ITEM.getKey(ScanningManager.getItemFromParms(player, obj).getItem())));
        }

        @Override
        public void onSuccess(Player player, @Nullable Object obj) {
            AspectList list = aspects(player, obj);
            for (ResearchCategory category : ResearchCategories.CATEGORIES.values()) {
                ResearchManager.addKnowledge((ServerPlayer) player, KnowledgeType.OBSERVATION, category.key(), category.applyFormula(list));
            }
        }
    }

    /** 1.12 ScanAspect: the first thing with an aspect discovers it. */
    private record ScanAspect(Aspect aspect) implements IScanThing {
        @Override
        public List<String> getResearchKeys(Player player, @Nullable Object obj) {
            AspectList list = aspects(player, obj);
            return list != null && list.getAmount(this.aspect) > 0 ? List.of("!" + this.aspect.getTag()) : List.of();
        }

        @Override
        public void onSuccess(Player player, @Nullable Object obj) {
            ResearchManager.addKnowledge((ServerPlayer) player, KnowledgeType.OBSERVATION, "AUROMANCY", 1);
            ResearchManager.addKnowledge((ServerPlayer) player, KnowledgeType.OBSERVATION, "ALCHEMY", 1);
        }
    }

    private ModResearch() {}
}
