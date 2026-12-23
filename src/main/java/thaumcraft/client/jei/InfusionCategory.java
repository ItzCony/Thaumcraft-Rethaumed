package thaumcraft.client.jei;

import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.client.gui.GuiUtil;
import thaumcraft.init.ModBlocks;

/** The central item with the others in a circle around it, as they stand on the pedestals. */
final class InfusionCategory extends AspectCategory<InfusionRecipe> {
    private static final int CENTRE = 47;
    private static final int RADIUS = 38;

    /** shortcut: room for eight aspects, the most of 1.12 is seven; make it taller when a datapack needs more. */
    InfusionCategory(IGuiHelper gui) {
        super(JeiThaumcraft.INFUSION.get(), "recipe.type.infusion", gui.createDrawableItemLike(ModBlocks.INFUSION_MATRIX), 138, 106, 103, 36, 2);
    }

    @Override
    AspectList aspects(InfusionRecipe recipe) {
        return recipe.aspects();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<InfusionRecipe> recipe, IFocusGroup focuses) {
        builder.addInputSlot(CENTRE - 8, CENTRE - 8).add(recipe.value().central());
        List<Ingredient> components = recipe.value().components();
        for (int i = 0; i < components.size(); i++) {
            float angle = (-90.0F + i * 360.0F / components.size()) * Mth.DEG_TO_RAD;
            builder.addInputSlot(CENTRE - 8 + Math.round(Mth.cos(angle) * RADIUS), CENTRE - 8 + Math.round(Mth.sin(angle) * RADIUS))
                    .setStandardSlotBackground().add(components.get(i));
        }
        builder.addOutputSlot(112, 6).setOutputSlotBackground().add(recipe.value().getRecipeOutput());
    }

    @Override
    public void draw(RecipeHolder<InfusionRecipe> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        GuiUtil.rect(g, OVERLAY, CENTRE - 28, CENTRE - 21, 200, 77, 60, 44, GuiUtil.WHITE);
        GuiUtil.text(g, I18n.get("tc.inst") + " " + I18n.get("tc.inst." + Math.min(5, recipe.value().instability() / 2)), 0, 98, 1.0F, INK, false, false);
        super.draw(recipe, slots, g, mouseX, mouseY);
    }
}
