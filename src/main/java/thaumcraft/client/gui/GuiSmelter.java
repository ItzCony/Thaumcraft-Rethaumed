package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerSmelter;

/** Port of 1.12.2 GuiSmelter. */
public class GuiSmelter extends AbstractContainerScreen<ContainerSmelter> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/gui_smelter.png");

    public GuiSmelter(ContainerSmelter menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        this.draw(graphics, 0, 0, 0, 0, this.imageWidth, this.imageHeight);
        int burn = this.menu.getBurnTimeRemainingScaled(20);
        this.draw(graphics, 80, 26 + 20 - burn, 176, 20 - burn, 16, burn);
        int cook = this.menu.getCookProgressScaled(46);
        this.draw(graphics, 106, 13 + 46 - cook, 216, 46 - cook, 9, cook);
        int vis = this.menu.getVisScaled(48);
        this.draw(graphics, 61, 12 + 48 - vis, 200, 48 - vis, 8, vis);
        this.draw(graphics, 60, 8, 232, 0, 10, 55);
    }

    private void draw(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        if (height > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEX, this.leftPos + x, this.topPos + y, u, v, width, height, 256, 256);
        }
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
