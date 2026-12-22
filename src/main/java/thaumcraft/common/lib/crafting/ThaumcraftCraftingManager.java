package thaumcraft.common.lib.crafting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionEnchantmentRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.init.ModDataMaps;
import thaumcraft.init.ModRecipes;

/**
 * Port of the aspect half of 1.12.2 {@code thaumcraft.common.lib.crafting.ThaumcraftCraftingManager}
 * (getObjectTags / getBonusTags / generateTags*). The recipe matching half comes with the crucible,
 * arcane and infusion recipe ports.
 * <p>
 * 1.12 computed and cached aspects lazily on both sides. In 26.1 only the server knows the recipes, so
 * the server resolves every item once per datapack (re)load ({@link #rebuild}) and sends the table to
 * the clients ({@link thaumcraft.common.lib.network.SyncAspectsPayload}). Per-stack bonuses (armor,
 * tools, enchantments, contained essentia) are still added on demand by {@link #getObjectTags}.
 */
public final class ThaumcraftCraftingManager {
    private static final int MAX_AMOUNT = 500;

    /** Base aspects of every item that has any (data map entries + recipe generated), without stack bonuses. */
    private static volatile Map<Item, AspectList> objectTags = Map.of();

    /** 1.12 ConfigAspects: {@code registerEntityTag("Creeper", ..., new EntityTagsNBT("powered", (byte)1))}. */
    private static final AspectList POWERED_CREEPER = new AspectList()
            .add(Aspect.PLANT, 15).add(Aspect.FIRE, 15).add(Aspect.ENERGY, 15);

    private ThaumcraftCraftingManager() {}

    // ------------------------------------------------------------------ table

    public static Map<Item, AspectList> objectTags() {
        return objectTags;
    }

    /** Client side: replace the table with the one the server sent. */
    public static void setObjectTags(Map<Item, AspectList> tags, PotionBrewing brewing) {
        PotionAspects.brewing = brewing;
        objectTags = Collections.unmodifiableMap(new HashMap<>(tags));
    }

    public static void clear() {
        PotionAspects.brewing = PotionBrewing.EMPTY;
        objectTags = Map.of();
    }

    /** Server side: resolve all items against the current recipes and data maps. */
    public static void rebuild(RecipeMap recipes, PotionBrewing brewing) {
        PotionAspects.brewing = brewing;
        long start = System.nanoTime();
        Generator generator = new Generator(recipes);
        Map<Item, AspectList> out = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            AspectList list = generator.lookup(item, new ArrayList<>());
            if (list != null && list.size() > 0) {
                out.put(item, list);
            }
        }
        objectTags = Collections.unmodifiableMap(out);
        Thaumcraft.LOGGER.info("Resolved aspects for {} items in {} ms", out.size(), (System.nanoTime() - start) / 1_000_000L);
    }

    // ------------------------------------------------------------------ queries

    /**
     * 1.12 findMatchingCrucibleRecipe: of the crucible recipes matching the dropped item and the dissolved aspects,
     * the one that uses the most aspects (the most specific one); the first registered wins ties.
     */
    public static @Nullable CrucibleRecipe findMatchingCrucibleRecipe(ServerLevel level, @Nullable Player player, AspectList aspects, ItemStack lastDrop) {
        if (player == null) {
            return null; // nobody around knows the recipe: the item is just dissolved
        }
        CrucibleRecipe.Input input = new CrucibleRecipe.Input(lastDrop.copyWithCount(1), aspects);
        CrucibleRecipe out = null;
        int highest = 0;
        for (RecipeHolder<CrucibleRecipe> holder : level.recipeAccess().recipeMap().byType(ModRecipes.CRUCIBLE_TYPE.get())) {
            CrucibleRecipe recipe = holder.value();
            if (ThaumcraftCapabilities.knowsResearchStrict(player, recipe.research()) && recipe.matches(input, level) && recipe.aspects().visSize() > highest) {
                highest = recipe.aspects().visSize();
                out = recipe;
            }
        }
        return out;
    }

    /** 1.12 getObjectTags: the item's aspects plus the bonuses of this particular stack. Never null for a non-empty stack. */
    public static @Nullable AspectList getObjectTags(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        AspectList potion = PotionAspects.ofItem(stack);
        return capAspects(getBonusTags(stack, potion != null ? potion : objectTags.get(stack.getItem())), MAX_AMOUNT);
    }

    /** 1.12 generateTags: on 26.1 recipe generation happens once on the server, so this is a table lookup. */
    public static @Nullable AspectList generateTags(ItemStack stack) {
        AspectList list = stack.isEmpty() ? null : objectTags.get(stack.getItem());
        return list == null ? null : list.copy();
    }

    /** 1.12 AspectHelper.getEntityAspects. */
    public static @Nullable AspectList getEntityTags(Entity entity) {
        if (entity instanceof Player player) {
            AspectList tags = new AspectList();
            tags.add(Aspect.MAN, 4);
            Random rand = new Random(player.getScoreboardName().hashCode());
            Aspect[] posa = Aspect.aspects.values().toArray(new Aspect[0]);
            tags.add(posa[rand.nextInt(posa.length)], 15);
            tags.add(posa[rand.nextInt(posa.length)], 15);
            tags.add(posa[rand.nextInt(posa.length)], 15);
            return tags;
        }
        if (entity instanceof Creeper creeper && creeper.isPowered()) {
            return POWERED_CREEPER.copy();
        }
        if (entity instanceof EntityWisp wisp) {
            return wisp.getAspect() == null ? null : new AspectList().add(wisp.getAspect(), 5).add(Aspect.AURA, 5).add(Aspect.FLIGHT, 5);
        }
        if (entity instanceof EntityPech pech) {
            Aspect own = pech.getPechType() == EntityPech.MAGE ? Aspect.AVERSION : pech.getPechType() == EntityPech.STALKER ? Aspect.MAGIC : Aspect.DESIRE;
            return new AspectList().add(Aspect.MAN, 10).add(Aspect.AURA, 5).add(Aspect.EXCHANGE, 10).add(own, 5);
        }
        AspectList tags = entity.getType().builtInRegistryHolder().getData(ModDataMaps.ENTITY_ASPECTS);
        return tags == null ? null : tags.copy();
    }

    // ------------------------------------------------------------------ 1.12 helpers

    private static @Nullable AspectList capAspects(@Nullable AspectList sourcetags, int amount) {
        if (sourcetags == null) {
            return null;
        }
        AspectList out = new AspectList();
        for (Aspect aspect : sourcetags.getAspects()) {
            if (aspect != null) {
                out.merge(aspect, Math.min(amount, sourcetags.getAmount(aspect)));
            }
        }
        return out;
    }

    private static final Map<ResourceKey<Enchantment>, BiConsumer<AspectList, Integer>> ENCHANTMENT_ASPECTS = new HashMap<>();

    private static void ench(ResourceKey<Enchantment> key, BiConsumer<AspectList, Integer> bonus) {
        ENCHANTMENT_ASPECTS.put(key, bonus);
    }

    static {
        ench(Enchantments.AQUA_AFFINITY, (t, l) -> t.merge(Aspect.WATER, l));
        ench(Enchantments.BANE_OF_ARTHROPODS, (t, l) -> t.merge(Aspect.BEAST, l / 2).merge(Aspect.AVERSION, l / 2));
        ench(Enchantments.BLAST_PROTECTION, (t, l) -> t.merge(Aspect.PROTECT, l / 2).merge(Aspect.ENTROPY, l / 2));
        ench(Enchantments.EFFICIENCY, (t, l) -> t.merge(Aspect.TOOL, l));
        ench(Enchantments.FEATHER_FALLING, (t, l) -> t.merge(Aspect.FLIGHT, l));
        ench(Enchantments.FIRE_ASPECT, (t, l) -> t.merge(Aspect.FIRE, l / 2).merge(Aspect.AVERSION, l / 2));
        ench(Enchantments.FIRE_PROTECTION, (t, l) -> t.merge(Aspect.PROTECT, l / 2).merge(Aspect.FIRE, l / 2));
        ench(Enchantments.FLAME, (t, l) -> t.merge(Aspect.FIRE, l));
        ench(Enchantments.FORTUNE, (t, l) -> t.merge(Aspect.DESIRE, l));
        ench(Enchantments.INFINITY, (t, l) -> t.merge(Aspect.CRAFT, l));
        ench(Enchantments.KNOCKBACK, (t, l) -> t.merge(Aspect.AIR, l));
        ench(Enchantments.LOOTING, (t, l) -> t.merge(Aspect.DESIRE, l));
        ench(Enchantments.POWER, (t, l) -> t.merge(Aspect.AVERSION, l));
        ench(Enchantments.PROJECTILE_PROTECTION, (t, l) -> t.merge(Aspect.PROTECT, l));
        ench(Enchantments.PROTECTION, (t, l) -> t.merge(Aspect.PROTECT, l));
        ench(Enchantments.PUNCH, (t, l) -> t.merge(Aspect.AIR, l));
        ench(Enchantments.RESPIRATION, (t, l) -> t.merge(Aspect.AIR, l));
        ench(Enchantments.SHARPNESS, (t, l) -> t.merge(Aspect.AVERSION, l));
        ench(Enchantments.SILK_TOUCH, (t, l) -> t.merge(Aspect.EXCHANGE, l));
        ench(Enchantments.THORNS, (t, l) -> t.merge(Aspect.AVERSION, l));
        ench(Enchantments.SMITE, (t, l) -> t.merge(Aspect.UNDEAD, l / 2).merge(Aspect.AVERSION, l / 2));
        ench(Enchantments.UNBREAKING, (t, l) -> t.merge(Aspect.EARTH, l));
        ench(Enchantments.DEPTH_STRIDER, (t, l) -> t.merge(Aspect.WATER, l));
        ench(Enchantments.LUCK_OF_THE_SEA, (t, l) -> t.merge(Aspect.DESIRE, l));
        ench(Enchantments.LURE, (t, l) -> t.merge(Aspect.BEAST, l));
        ench(Enchantments.FROST_WALKER, (t, l) -> t.merge(Aspect.COLD, l));
        ench(Enchantments.MENDING, (t, l) -> t.merge(Aspect.CRAFT, l));
    }

    /** 1.12 harvest levels by the tool's "incorrect for drops" tag (wood/gold 0, stone 1, iron 2, diamond 3). */
    private static final Map<TagKey<Block>, Integer> HARVEST_LEVEL = Map.of(
            BlockTags.INCORRECT_FOR_WOODEN_TOOL, 0,
            BlockTags.INCORRECT_FOR_GOLD_TOOL, 0,
            BlockTags.INCORRECT_FOR_STONE_TOOL, 1,
            BlockTags.INCORRECT_FOR_COPPER_TOOL, 1,
            BlockTags.INCORRECT_FOR_IRON_TOOL, 2,
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 3,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4);

    /** 1.12 getBonusTags. */
    private static AspectList getBonusTags(ItemStack stack, @Nullable AspectList sourcetags) {
        AspectList tmp = new AspectList();
        if (stack.isEmpty()) {
            return tmp;
        }
        Item item = stack.getItem();
        if (item instanceof IEssentiaContainerItem container && !container.ignoreContainedAspects()) {
            // the stack's own essentia replaces the item's aspects
            AspectList contained = container.getAspects(stack);
            if (contained != null) {
                for (Aspect tag : contained.getAspects()) {
                    if (contained.getAmount(tag) > 0) {
                        tmp.add(tag, contained.getAmount(tag));
                    }
                }
            }
        } else if (sourcetags != null) {
            for (Aspect tag : sourcetags.getAspects()) {
                if (tag != null) {
                    tmp.add(tag, sourcetags.getAmount(tag));
                }
            }
        }

        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double armor = stack.has(DataComponents.EQUIPPABLE) ? addedValue(modifiers, Attributes.ARMOR) : 0.0;
        if (armor > 0.0) {
            tmp.merge(Aspect.PROTECT, (int) armor * 4);
        } else if (stack.is(ItemTags.SWORDS)) {
            // 1.12 ItemSword.getAttackDamage() is the material bonus; the 26.1 modifier is 3 + that bonus
            float material = (float) addedValue(modifiers, Attributes.ATTACK_DAMAGE) - 3.0F;
            if (material + 1.0F > 0.0F) {
                tmp.merge(Aspect.AVERSION, (int) (material + 1.0F) * 4);
            }
        } else if (item instanceof BowItem) {
            tmp.merge(Aspect.AVERSION, 10).merge(Aspect.FLIGHT, 5);
        } else if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS)) {
            int level = harvestLevel(stack.get(DataComponents.TOOL));
            if (level >= 0) {
                tmp.merge(Aspect.TOOL, (level + 1) * 4);
            }
        } else if (item instanceof ShearsItem || stack.is(ItemTags.HOES)) {
            int max = stack.getMaxDamage();
            if (max <= 59) {
                tmp.merge(Aspect.TOOL, 4);
            } else if (max <= 131) {
                tmp.merge(Aspect.TOOL, 8);
            } else if (max <= 250) {
                tmp.merge(Aspect.TOOL, 12);
            } else {
                tmp.merge(Aspect.TOOL, 16);
            }
        }

        if (stack.is(Tags.Items.DYES)) {
            tmp.merge(Aspect.SENSES, 5);
        }

        int magic = 0;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int lvl = entry.getIntValue();
            enchantment.unwrapKey().map(ENCHANTMENT_ASPECTS::get).ifPresent(bonus -> bonus.accept(tmp, lvl));
            // 1.12 rarity weights: common 10, uncommon 5 (+2), rare 2 (+4), very rare 1 (+6)
            int weight = enchantment.value().getWeight();
            if (weight < 2) {
                magic += 6;
            } else if (weight < 5) {
                magic += 4;
            } else if (weight < 10) {
                magic += 2;
            }
            magic += lvl;
        }
        if (magic > 0) {
            tmp.merge(Aspect.MAGIC, magic);
        }

        // 1.12 merged zero amounts (e.g. lvl / 2 at level 1) into the list; drop them instead
        for (Aspect tag : tmp.getAspects()) {
            if (tmp.getAmount(tag) <= 0) {
                tmp.remove(tag);
            }
        }
        return AspectHelper.cullTags(tmp);
    }

    private static double addedValue(ItemAttributeModifiers modifiers, Holder<Attribute> attribute) {
        double sum = 0.0;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.attribute().value() == attribute.value() && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
                sum += entry.modifier().amount();
            }
        }
        return sum;
    }

    private static int harvestLevel(@Nullable Tool tool) {
        if (tool != null) {
            for (Tool.Rule rule : tool.rules()) {
                if (rule.correctForDrops().isPresent() && !rule.correctForDrops().get()) {
                    Integer level = rule.blocks().unwrapKey().map(HARVEST_LEVEL::get).orElse(null);
                    if (level != null) {
                        return level;
                    }
                }
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ recipe generation (server)

    private record CraftingCandidate(CraftingRecipe recipe, List<Ingredient> ingredients, ItemStack output, int vis) {}

    /** One resolution pass over the registries; mirrors the 1.12 lazy objectTags cache + history recursion guard. */
    private static final class Generator {
        private final Map<Item, List<CraftingCandidate>> craftingByOutput = new HashMap<>();
        /** First registered crucible recipe per output item (1.12 ThaumcraftApi.getCrucibleRecipe). */
        private final Map<Item, CrucibleRecipe> crucibleByOutput = new HashMap<>();
        /** First registered infusion recipe per output item (1.12 ThaumcraftApi.getInfusionRecipe). */
        private final Map<Item, InfusionRecipe> infusionByOutput = new HashMap<>();
        private final Map<Item, AspectList> cache = new HashMap<>();

        Generator(RecipeMap recipes) {
            for (RecipeHolder<CraftingRecipe> holder : recipes.byType(RecipeType.CRAFTING)) {
                this.addCrafting(holder, holder.value(), 0);
            }
            for (RecipeHolder<ArcaneRecipe> holder : recipes.byType(ModRecipes.ARCANE_TYPE.get())) {
                this.addCrafting(holder, holder.value().recipe(), holder.value().vis());
            }
            for (RecipeHolder<CrucibleRecipe> holder : recipes.byType(ModRecipes.CRUCIBLE_TYPE.get())) {
                this.crucibleByOutput.putIfAbsent(holder.value().getRecipeOutput().getItem(), holder.value());
            }
            for (RecipeHolder<InfusionRecipe> holder : recipes.byType(ModRecipes.INFUSION_TYPE.get())) {
                if (!(holder.value() instanceof InfusionEnchantmentRecipe)) {
                    this.infusionByOutput.putIfAbsent(holder.value().getRecipeOutput().getItem(), holder.value());
                }
            }
        }

        private void addCrafting(RecipeHolder<?> holder, CraftingRecipe recipe, int vis) {
            try {
                if (recipe.isSpecial()) {
                    return;
                }
                PlacementInfo placement = recipe.placementInfo();
                if (placement.isImpossibleToPlace()) {
                    return;
                }
                List<Ingredient> ingredients = placement.ingredients();
                ItemStack output = recipe.assemble(input(ingredients));
                if (!output.isEmpty()) {
                    this.craftingByOutput.computeIfAbsent(output.getItem(), i -> new ArrayList<>())
                            .add(new CraftingCandidate(recipe, ingredients, output, vis));
                }
            } catch (RuntimeException e) {
                Thaumcraft.LOGGER.debug("Skipping recipe {} for aspect generation: {}", holder.id(), e.toString());
            }
        }

        private static ItemStack first(Ingredient ingredient) {
            return ingredient.items().findFirst().map(h -> new ItemStack(h)).orElse(ItemStack.EMPTY);
        }

        private static CraftingInput input(List<Ingredient> ingredients) {
            int n = ingredients.size();
            int width = n <= 9 ? 3 : n;
            int height = n <= 9 ? 3 : 1;
            List<ItemStack> items = new ArrayList<>(width * height);
            for (Ingredient ingredient : ingredients) {
                items.add(first(ingredient));
            }
            while (items.size() < width * height) {
                items.add(ItemStack.EMPTY);
            }
            return CraftingInput.of(width, height, items);
        }

        /** Base aspects of an item (no stack bonus); null when unresolvable right now (recursion cycle). */
        @Nullable AspectList lookup(Item item, List<Item> history) {
            AspectList cached = this.cache.get(item);
            if (cached != null) {
                return cached;
            }
            AspectEntry entry = item.builtInRegistryHolder().getData(ModDataMaps.ITEM_ASPECTS);
            if (entry != null && entry.isFixed()) {
                AspectList list = entry.aspects().copy();
                this.cache.put(item, list);
                return list;
            }
            // 1.12 generateTags: the history list is shared and never popped, capped at 100 entries
            if (history.contains(item)) {
                return null;
            }
            history.add(item);
            if (history.size() >= 100) {
                return null;
            }

            AspectList result;
            if (entry == null) {
                result = capAspects(generateTagsFromRecipes(item, history), MAX_AMOUNT);
            } else {
                result = new AspectList();
                entry.base().ifPresent(base -> {
                    AspectList b = this.objectTags(new ItemStack(base), history);
                    if (b != null) {
                        result.add(b);
                    }
                });
                result.add(entry.aspects());
                if (entry.generate()) {
                    // 1.12 registerComplexObjectTag: given aspects plus whatever the recipes give
                    AspectList generated = capAspects(generateTagsFromRecipes(item, history), MAX_AMOUNT);
                    if (generated != null) {
                        result.add(generated);
                    }
                }
            }
            AspectList stored = result == null ? new AspectList() : result;
            this.cache.put(item, stored);
            return stored;
        }

        /** 1.12 getObjectTags during generation: base aspects + stack bonus, capped. */
        private @Nullable AspectList objectTags(ItemStack stack, List<Item> history) {
            if (stack.isEmpty()) {
                return null;
            }
            return capAspects(getBonusTags(stack, this.lookup(stack.getItem(), history)), MAX_AMOUNT);
        }

        private @Nullable AspectList generateTagsFromRecipes(Item item, List<Item> history) {
            AspectList ret = this.generateTagsFromCrucibleRecipes(item, history);
            if (ret == null) {
                ret = this.generateTagsFromInfusionRecipes(item, history);
            }
            return ret != null ? ret : this.generateTagsFromCraftingRecipes(item, history);
        }

        private @Nullable AspectList generateTagsFromInfusionRecipes(Item item, List<Item> history) {
            InfusionRecipe recipe = this.infusionByOutput.get(item);
            if (recipe == null) {
                return null;
            }
            List<Ingredient> ingredients = new ArrayList<>();
            ingredients.add(recipe.central());
            ingredients.addAll(recipe.components());
            ItemStack output = recipe.getRecipeOutput();
            AspectList out = this.getAspectsFromIngredients(ingredients, output, null, history).copy();
            for (Aspect aspect : recipe.aspects().getAspects()) {
                int amount = (int) (Math.sqrt(recipe.aspects().getAmount(aspect)) / output.getCount());
                if (amount > 0) {
                    out.add(aspect, amount);
                }
            }
            return out;
        }

        private @Nullable AspectList generateTagsFromCrucibleRecipes(Item item, List<Item> history) {
            CrucibleRecipe recipe = this.crucibleByOutput.get(item);
            ItemStack catalyst = recipe == null ? ItemStack.EMPTY : first(recipe.catalyst());
            if (catalyst.isEmpty()) {
                return null;
            }
            AspectList out = new AspectList();
            AspectList catalystAspects = this.objectTags(catalyst, history);
            if (catalystAspects != null) {
                out.add(catalystAspects);
            }
            int count = recipe.getRecipeOutput().getCount();
            for (Aspect aspect : recipe.aspects().getAspects()) {
                int amount = (int) (Math.sqrt(recipe.aspects().getAmount(aspect)) / count);
                if (amount > 0) {
                    out.add(aspect, amount);
                }
            }
            return out;
        }

        private @Nullable AspectList generateTagsFromCraftingRecipes(Item item, List<Item> history) {
            AspectList ret = null;
            int value = Integer.MAX_VALUE;
            for (CraftingCandidate candidate : this.craftingByOutput.getOrDefault(item, List.of())) {
                try {
                    AspectList ph = this.getAspectsFromIngredients(candidate.ingredients(), candidate.output(), candidate.recipe(), history);
                    if (candidate.vis() > 0) {
                        ph.add(Aspect.MAGIC, (int) (Math.sqrt(1 + candidate.vis() / 2) / candidate.output().getCount()));
                    }
                    for (Aspect as : ph.copy().getAspects()) {
                        if (ph.getAmount(as) <= 0) {
                            ph.remove(as);
                        }
                    }
                    if (ph.visSize() < value && ph.visSize() > 0) {
                        ret = ph;
                        value = ph.visSize();
                    }
                } catch (RuntimeException e) {
                    Thaumcraft.LOGGER.debug("Aspect generation failed for a recipe of {}: {}", BuiltInRegistries.ITEM.getKey(item), e.toString());
                }
            }
            return ret;
        }

        private AspectList getAspectsFromIngredients(List<Ingredient> ingredients, ItemStack recipeOut, @Nullable CraftingRecipe recipe, List<Item> history) {
            AspectList out = new AspectList();
            AspectList mid = new AspectList();
            NonNullList<ItemStack> remaining = NonNullList.create();
            if (recipe != null) {
                remaining = recipe.getRemainingItems(input(ingredients));
            }

            for (Ingredient ingredient : ingredients) {
                AspectList obj = this.objectTags(first(ingredient), history);
                if (obj != null) {
                    for (Aspect as : obj.getAspects()) {
                        if (as != null) {
                            mid.add(as, obj.getAmount(as));
                        }
                    }
                }
            }

            for (ItemStack ri : remaining) {
                if (!ri.isEmpty()) {
                    AspectList obj = this.objectTags(ri, history);
                    if (obj != null) {
                        for (Aspect as : obj.getAspects()) {
                            mid.reduce(as, obj.getAmount(as));
                        }
                    }
                }
            }

            for (Aspect as : mid.getAspects()) {
                if (as != null) {
                    float v = mid.getAmount(as) * 0.75F / recipeOut.getCount();
                    if (v < 1.0F && v > 0.75) {
                        v = 1.0F;
                    }
                    out.add(as, (int) v);
                }
            }

            for (Aspect as : out.getAspects()) {
                if (out.getAmount(as) <= 0) {
                    out.remove(as);
                }
            }
            return out;
        }
    }
}
