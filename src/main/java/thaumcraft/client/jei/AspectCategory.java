package thaumcraft.client.jei;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.client.gui.GuiUtil;

/** Recipes that take essentia. The aspects are drawn in rows, the last one centred, as in the Thaumonomicon. */
abstract class AspectCategory<R extends Recipe<?>> extends AbstractRecipeCategory<RecipeHolder<R>> {
    /** The drawings of the Thaumonomicon. */
    static final Identifier OVERLAY = GuiUtil.texture("gui/gui_researchbook_overlay");
    static final int INK = 0xFF505050;
    private static final int CELL = 17;

    private final int left;
    private final int top;
    private final int perRow;

    @FunctionalInterface
    private interface Spot {
        void at(Aspect aspect, int amount, int x, int y);
    }

    /** @param left where the rows of {@code perRow} aspects begin */
    AspectCategory(IRecipeHolderType<R> type, String title, IDrawable icon, int width, int height, int left, int top, int perRow) {
        super(type, Component.translatable(title), icon, width, height);
        this.left = left;
        this.top = top;
        this.perRow = perRow;
    }

    abstract AspectList aspects(R recipe);

    private void forEachAspect(R recipe, Spot spot) {
        AspectList aspects = this.aspects(recipe);
        int size = aspects.size();
        int lastRow = (size - 1) / this.perRow;
        int shift = (this.perRow - size % this.perRow) % this.perRow * CELL / 2;
        int i = 0;
        for (Aspect aspect : aspects.getAspectsSortedByName()) {
            int row = i / this.perRow;
            spot.at(aspect, aspects.getAmount(aspect), this.left + i % this.perRow * CELL + (row == lastRow ? shift : 0), this.top + row * CELL);
            i++;
        }
    }

    @Override
    public void draw(RecipeHolder<R> recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        this.forEachAspect(recipe.value(), (aspect, amount, x, y) -> GuiUtil.aspect(g, aspect, x, y, amount));
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<R> recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        this.forEachAspect(recipe.value(), (aspect, amount, x, y) -> {
            if (GuiUtil.inside(x, y, 16, 16, mouseX, mouseY)) {
                tooltip.addAll(GuiUtil.aspectTip(aspect));
            }
        });
    }
}
