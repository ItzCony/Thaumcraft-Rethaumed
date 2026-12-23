package thaumcraft.client.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.crafting.RecipeHolder;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.client.gui.GuiUtil;
import thaumcraft.init.ModBlocks;

/** The catalyst falls into a crucible with the aspects in it. */
final class CrucibleCategory extends AspectCategory<CrucibleRecipe> {
    CrucibleCategory(IGuiHelper gui) {
        super(JeiThaumcraft.CRUCIBLE.get(), "recipe.type.crucible", gui.createDrawableItemLike(ModBlocks.CRUCIBLE), 124, 68, 15, 30, 3);
    }

    @Override
    AspectList aspects(CrucibleRecipe recipe) {
        return recipe.aspects();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CrucibleRecipe> recipe, IFocusGroup focuses) {
        builder.addInputSlot(1, 1).setStandardSlotBackground().add(recipe.value().catalyst());
        builder.addOutputSlot(103, 36).setOutputSlotBackground().add(recipe.value().getRecipeOutput());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<CrucibleRecipe> recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(72, 36);
    }

    @Override
    public void draw(RecipeHolder<CrucibleRecipe> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        GuiUtil.rect(g, OVERLAY, 21, 5, 100, 84, 11, 13, GuiUtil.WHITE);
        GuiUtil.rect(g, OVERLAY, 12, 20, 0, 20, 56, 48, GuiUtil.WHITE);
        super.draw(recipe, slots, g, mouseX, mouseY);
    }
}
