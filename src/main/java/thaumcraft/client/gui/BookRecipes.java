package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock;
import thaumcraft.common.lib.crafting.DustTriggerSimple;
import thaumcraft.init.ModDustTriggers;

/** The recipes as the Thaumonomicon shows them. The server sends them to the client for this. */
public final class BookRecipes {
    /** Filled on login and after /reload. */
    public static RecipeMap recipes = RecipeMap.EMPTY;

    /** The recipe, or the blueprint of a structure; null when a datapack removed it. */
    public static @Nullable Object get(Identifier id) {
        DustTriggerMultiblock blueprint = ModDustTriggers.BLUEPRINTS.get(id);
        if (blueprint != null) {
            return blueprint;
        }
        RecipeHolder<?> holder = recipes.byKey(ResourceKey.create(Registries.RECIPE, id));
        return holder == null ? null : holder.value();
    }

    private static String research(Object recipe) {
        return switch (recipe) {
            case ArcaneRecipe r -> r.research();
            case CrucibleRecipe r -> r.research();
            case InfusionRecipe r -> r.research();
            case DustTriggerMultiblock r -> r.research();
            case DustTriggerSimple r -> r.research();
            default -> "";
        };
    }

    public static boolean knows(Player player, @Nullable Object recipe) {
        return recipe != null && ThaumcraftCapabilities.knowsResearchStrict(player, research(recipe));
    }

    /** The bookmarks of the stage the player is at, and of the addenda, without what he may not see yet. */
    public static List<List<Identifier>> of(Player player, ResearchEntry entry) {
        List<List<Identifier>> all = new ArrayList<>();
        if (!entry.stages().isEmpty()) {
            all.addAll(entry.stages().get(stage(player, entry)).recipes());
        }
        if (ThaumcraftCapabilities.isResearchComplete(player, entry.key())) {
            for (ResearchEntry.Addendum a : entry.addenda()) {
                if (a.requiredResearch().stream().allMatch(r -> ThaumcraftCapabilities.knowsResearchStrict(player, r))) {
                    all.addAll(a.recipes());
                }
            }
        }
        List<List<Identifier>> out = new ArrayList<>();
        for (List<Identifier> group : all) {
            List<Identifier> known = group.stream().filter(id -> knows(player, get(id))).toList();
            if (!known.isEmpty()) {
                out.add(known);
            }
        }
        return out;
    }

    /** Index of the stage to show: the current one, or the last of a finished entry. */
    public static int stage(Player player, ResearchEntry entry) {
        int stage = ThaumcraftCapabilities.getKnowledge(player).getResearchStage(entry.key()) - 1;
        return Math.clamp(stage, 0, entry.stages().size() - 1);
    }

    /** What the recipe makes; empty for a structure. */
    public static ItemStack output(Identifier id) {
        return switch (get(id)) {
            case ArcaneRecipe r -> r.recipe().assemble(CraftingInput.EMPTY);
            case CrucibleRecipe r -> r.getRecipeOutput();
            case InfusionRecipe r -> r.getRecipeOutput();
            case CraftingRecipe r -> r.assemble(CraftingInput.EMPTY);
            case null, default -> ItemStack.EMPTY;
        };
    }

    public static List<ItemStack> stacks(Ingredient ingredient) {
        ContextMap context = SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
        return ingredient.display().resolveForStacks(context);
    }

    /** Where to read how to make {@code stack}; the list is empty when that research is not known yet, null when no page has it. */
    public static @Nullable List<Identifier> find(Player player, ItemStack stack) {
        if (cachedAt != player.tickCount / 40) { // searching all the pages for every slot in every frame is too much
            cachedAt = player.tickCount / 40;
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(stack.typeHolder().getRegisteredName() + stack.getComponentsPatch(),
                k -> Optional.ofNullable(search(player, stack))).orElse(null);
    }

    private static final Map<String, Optional<List<Identifier>>> CACHE = new HashMap<>();
    private static int cachedAt;

    private static @Nullable List<Identifier> search(Player player, ItemStack stack) {
        boolean unknown = false;
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            for (ResearchEntry.Stage stage : entry.stages()) {
                for (List<Identifier> group : stage.recipes()) {
                    for (Identifier id : group) {
                        if (ItemStack.isSameItemSameComponents(output(id), stack)) {
                            if (knows(player, get(id)) && ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(entry.key())) {
                                return List.of(id);
                            }
                            unknown = true;
                        }
                    }
                }
            }
        }
        return unknown ? List.of() : null;
    }

    private BookRecipes() {}
}
