package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.common.container.ContainerPech;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiPech. */
public class GuiPech extends AbstractContainerScreen<ContainerPech> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_pech");
    private static final int DICE_X = 67;
    private static final int DICE_Y = 24;
    private static final int DICE_SIZE = 25;

    public GuiPech(ContainerPech menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 175, 232);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        GuiUtil.rect(graphics, TEX, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.canTrade()) {
            GuiUtil.rect(graphics, TEX, this.leftPos + DICE_X, this.topPos + DICE_Y, 176, 0, DICE_SIZE, DICE_SIZE);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        if (this.menu.canTrade() && GuiUtil.inside(this.leftPos + DICE_X, this.topPos + DICE_Y, DICE_SIZE, DICE_SIZE, event.x(), event.y())) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ContainerPech.BUTTON_TRADE);
            GuiUtil.play(ModSounds.PECH_DICE.get(), 0.5F, 0.95F + this.minecraft.level.getRandom().nextFloat() * 0.1F);
            return true;
        }
        return handled;
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
