package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import thaumcraft.client.KeyHandler;
import thaumcraft.common.container.ContainerPlayerExpanded;

/** Port of GuiPlayerExpanded of Baubles 1.5.2. */
public class GuiPlayerExpanded extends AbstractContainerScreen<ContainerPlayerExpanded> {
    static final Identifier TEX = GuiUtil.texture("gui/expanded_inventory");

    private final EffectsInInventory effects;

    public GuiPlayerExpanded(ContainerPlayerExpanded menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.titleLabelX = 115;
        this.titleLabelY = 8;
        this.effects = new EffectsInInventory(this);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        this.effects.extractRenderState(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    @Override
    public boolean showsActiveEffects() {
        return this.effects.canSeeEffects();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(graphics, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);
        for (Slot slot : this.menu.slots) {
            if (slot.hasItem() && slot.getMaxStackSize() == 1) { // over the picture of an empty slot
                GuiUtil.rect(graphics, TEX, x + slot.x, y + slot.y, 200, 0, 16, 16);
            }
        }
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x + 26, y + 8, x + 75, y + 78, 30, 0.0625F, mouseX, mouseY, this.minecraft.player);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (KeyHandler.BAUBLES.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
