package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.common.container.ContainerHandMirror;

/** Port of 1.12.2 GuiHandMirror; the slot in use is crossed out. */
public class GuiHandMirror extends AbstractContainerScreen<ContainerHandMirror> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_handmirror");

    private final int heldSlot;

    public GuiHandMirror(ContainerHandMirror menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.heldSlot = inventory.getSelectedSlot();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        GuiUtil.rect(graphics, TEX, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractContents(graphics, mouseX, mouseY, a);
        GuiUtil.rect(graphics, TEX, this.leftPos + 8 + this.heldSlot * 18, this.topPos + 142, 240, 0, 16, 16);
    }

    @Override
    protected boolean checkHotbarKeyPressed(KeyEvent event) {
        return false;
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
