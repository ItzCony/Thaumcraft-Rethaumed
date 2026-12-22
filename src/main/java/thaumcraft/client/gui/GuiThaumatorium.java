package thaumcraft.client.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.common.container.ContainerThaumatorium;
import thaumcraft.common.lib.network.SelectThaumatoriumRecipePayload;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.init.ModRecipes;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiThaumatorium: six recipes at a time to switch on and off, and the essentia of the chosen ones. */
public class GuiThaumatorium extends AbstractContainerScreen<ContainerThaumatorium> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_thaumatorium");
    private static final int SHOWN = 6;
    private static final int MAX_ASPECTS = 8;
    private static final int UPDATE_INTERVAL = 500;

    private final TileThaumatorium tile;
    private List<RecipeHolder<CrucibleRecipe>> choices = List.of();
    private long nextUpdate;
    /** First row of recipes that is shown. */
    private int row;

    public GuiThaumatorium(ContainerThaumatorium menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 175, 216);
        this.tile = menu.thaumatorium;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        long time = System.currentTimeMillis();
        if (time > this.nextUpdate) {
            this.choices = this.tile.choices(BookRecipes.recipes.byType(ModRecipes.CRUCIBLE_TYPE.get()), this.minecraft.player);
            this.nextUpdate = time + UPDATE_INTERVAL;
            this.row = this.choices.size() <= SHOWN ? 0 : Math.min(this.row, this.choices.size() / 2);
        }
        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(graphics, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);
        if (this.canScrollUp()) {
            GuiUtil.rect(graphics, TEX, x + 82, y + 56, 176, 56, 8, 11);
        }
        if (this.canScrollDown()) {
            GuiUtil.rect(graphics, TEX, x + 82, y + 93, 176, 93, 8, 11);
        }
        RecipeHolder<CrucibleRecipe> current = this.current(time);
        if (current != null) {
            this.drawAspects(graphics, x, y, current.value().aspects());
        }
        if (this.tile.maxRecipes > 1) {
            GuiUtil.text(graphics, this.tile.orders.size() + "/" + this.tile.maxRecipes, x + 64, y + 48, 0.5F, GuiUtil.WHITE, true, false);
        }
        for (int i = 0; i < SHOWN && this.choice(i) != null; i++) {
            RecipeHolder<CrucibleRecipe> choice = this.choice(i);
            int iconX = iconX(x, i);
            int iconY = iconY(y, i);
            if (this.tile.isOrdered(choice.id())) {
                int glow = ARGB.white(0.7F);
                GuiUtil.rect(graphics, TEX, iconX, iconY, 176, 8, 16, 16, glow);
                if (this.tile.orders.size() > 1 && choice == current) {
                    GuiUtil.rect(graphics, TEX, iconX, iconY, 176, 8, 16, 16, glow);
                }
            }
            ItemStack result = choice.value().getRecipeOutput();
            graphics.item(result, iconX, iconY);
            graphics.itemDecorations(this.font, result, iconX, iconY);
            if (GuiUtil.inside(iconX, iconY, 16, 16, mouseX, mouseY)) {
                graphics.setTooltipForNextFrame(this.font, result, mouseX, mouseY);
            }
        }
    }

    /** The chosen recipes take turns. */
    private @Nullable RecipeHolder<CrucibleRecipe> current(long time) {
        if (this.tile.orders.isEmpty()) {
            return null;
        }
        var id = this.tile.orders.get((int) (time / 1000L % this.tile.orders.size())).recipe();
        return this.choices.stream().filter(choice -> choice.id().equals(id)).findFirst().orElse(null);
    }

    private void drawAspects(GuiGraphicsExtractor graphics, int x, int y, AspectList needed) {
        Aspect[] aspects = needed.getAspectsSortedByName();
        for (int i = 0; i < Math.min(aspects.length, MAX_ASPECTS); i++) {
            int left = x + 98 + 16 * (i % 2);
            int top = y + 40 + 20 * (i / 2);
            int amount = needed.getAmount(aspects[i]);
            GuiUtil.rect(graphics, TEX, left, top, 176, 4, 12, 3);
            int filled = (int) ((float) this.tile.essentia.getAmount(aspects[i]) / amount * 12.0F);
            if (filled > 0) {
                GuiUtil.rect(graphics, TEX, left, top, 176, 0, filled, 3, ARGB.opaque(aspects[i].getColor()));
            }
            GuiUtil.aspect(graphics, aspects[i], left - 2, top - 16, amount);
        }
    }

    private @Nullable RecipeHolder<CrucibleRecipe> choice(int i) {
        int index = this.row * 2 + i;
        return index < this.choices.size() ? this.choices.get(index) : null;
    }

    private static int iconX(int left, int i) {
        return left + 48 + i % 2 * 16;
    }

    private static int iconY(int top, int i) {
        return top + 56 + i / 2 * 16;
    }

    private boolean canScrollUp() {
        return this.row > 0;
    }

    private boolean canScrollDown() {
        return this.row < this.choices.size() / 2.0F - 3.0F;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        for (int i = 0; i < SHOWN && this.choice(i) != null; i++) {
            if (GuiUtil.inside(iconX(this.leftPos, i), iconY(this.topPos, i), 16, 16, event.x(), event.y())) {
                ClientPacketDistributor.sendToServer(new SelectThaumatoriumRecipePayload(this.choice(i).id()));
                GuiUtil.play(ModSounds.HHON.get(), 0.3F, 1.0F);
                this.nextUpdate = 0L;
                return true;
            }
        }
        int step = this.canScrollUp() && GuiUtil.inside(this.leftPos + 82, this.topPos + 56, 8, 11, event.x(), event.y()) ? -1
                : this.canScrollDown() && GuiUtil.inside(this.leftPos + 82, this.topPos + 93, 8, 11, event.x(), event.y()) ? 1 : 0;
        if (step != 0) {
            this.row += step;
            GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
            this.nextUpdate = 0L;
            return true;
        }
        return handled;
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
