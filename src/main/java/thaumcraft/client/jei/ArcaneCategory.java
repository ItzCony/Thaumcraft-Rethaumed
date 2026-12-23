package thaumcraft.client.jei;

import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.client.gui.BookRecipes;
import thaumcraft.client.gui.GuiUtil;
import thaumcraft.common.container.InventoryArcaneWorkbench;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** A crafting recipe with the vis it costs and the crystals under it. */
final class ArcaneCategory extends AbstractRecipeCategory<RecipeHolder<ArcaneRecipe>> {
    private static final int VIS_X = 58;

    private final ICraftingGridHelper grid;

    ArcaneCategory(IGuiHelper gui) {
        super(JeiThaumcraft.ARCANE.get(), Component.translatable("recipe.type.arcane"), gui.createDrawableItemLike(ModBlocks.ARCANE_WORKBENCH), 116, 76);
        this.grid = gui.createCraftingGridHelper();
    }

    /** The 15 input slots are those of the workbench, in its order: the "+" button counts on that. */
    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ArcaneRecipe> holder, IFocusGroup focuses) {
        CraftingRecipe recipe = holder.value().recipe();
        if (recipe instanceof ShapedRecipe shaped) {
            this.grid.createAndSetIngredients(builder, shaped.getIngredients().stream().map(i -> i.orElse(null)).toList(),
                    shaped.getWidth(), shaped.getHeight());
        } else {
            this.grid.createAndSetIngredients(builder, recipe.placementInfo().ingredients(), 0, 0);
        }
        List<Aspect> crystals = InventoryArcaneWorkbench.CRYSTALS;
        for (int i = 0; i < crystals.size(); i++) {
            IRecipeSlotBuilder slot = builder.addInputSlot(5 + i * 18, 59).setStandardSlotBackground();
            int amount = holder.value().crystals().getAmount(crystals.get(i));
            if (amount > 0) {
                slot.add(ModItems.CRYSTAL_ESSENCE.get().makeStack(crystals.get(i)).copyWithCount(amount));
            }
        }
        this.grid.createAndSetOutputs(builder, List.of(BookRecipes.output(holder.id().identifier())));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<ArcaneRecipe> recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(61, 19);
    }

    @Override
    public void draw(RecipeHolder<ArcaneRecipe> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        GuiUtil.rect(g, AspectCategory.OVERLAY, VIS_X, 0, 68, 76, 12, 12, GuiUtil.WHITE);
        GuiUtil.text(g, Integer.toString(recipe.value().vis()), VIS_X + 14, 2, 1.0F, AspectCategory.INK, false, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<ArcaneRecipe> recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (GuiUtil.inside(VIS_X, 0, 32, 12, mouseX, mouseY)) {
            tooltip.add(Component.translatable("wandtable.text1"));
        }
    }
}
