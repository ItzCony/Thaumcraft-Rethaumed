package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.container.ContainerPotionSprayer;
import thaumcraft.common.tiles.devices.TilePotionSprayer;

/** Port of 1.12.2 GuiPotionSprayer. */
public class GuiPotionSprayer extends AbstractContainerScreen<ContainerPotionSprayer> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_potion_sprayer");

    private final TilePotionSprayer sprayer;

    public GuiPotionSprayer(ContainerPotionSprayer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 192, 233);
        this.sprayer = menu.tile;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(graphics, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);
        int charges = this.sprayer.charges;
        if (charges > 0) {
            GuiUtil.rect(graphics, TEX, x + 128, y + 36 + (TilePotionSprayer.MAX_CHARGES - charges) * 9, 232, this.minecraft.player.tickCount % 256,
                    8, charges * 9, ARGB.opaque(this.sprayer.color));
        }
        Aspect[] aspects = this.sprayer.recipe.getAspectsSortedByName();
        for (int i = 0; i < aspects.length; i++) {
            int left = x + 79 + 22 * (i % 2);
            int bottom = y + 46 + 16 * (i / 2);
            int needed = this.sprayer.recipe.getAmount(aspects[i]);
            int filled = (int) ((float) this.sprayer.recipeProgress.getAmount(aspects[i]) / needed * 14.0F);
            GuiUtil.rect(graphics, TEX, left + 17, bottom - 14, 192, 56, 2, 14, 0xFF333333);
            GuiUtil.rect(graphics, TEX, left + 17, bottom - filled, 192, 56, 2, filled, ARGB.opaque(aspects[i].getColor()));
            GuiUtil.aspect(graphics, aspects[i], left, bottom - 15, needed);
        }
        GuiUtil.rect(graphics, TEX, x + 125, y + 28, 205, 28, 14, 88);
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
