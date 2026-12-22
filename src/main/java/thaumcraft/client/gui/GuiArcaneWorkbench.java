package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.InventoryArcaneWorkbench;
import thaumcraft.common.items.casters.CasterManager;

/** Port of 1.12.2 GuiArcaneWorkbench. */
public class GuiArcaneWorkbench extends AbstractContainerScreen<ContainerArcaneWorkbench> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/gui/arcaneworkbench.png");

    public GuiArcaneWorkbench(ContainerArcaneWorkbench menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 190, 234);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEX, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

        // a spinning glow behind every crystal slot the recipe uses
        for (int i = 0; i < InventoryArcaneWorkbench.CRYSTALS.size(); i++) {
            if (!this.menu.needsCrystal(i)) {
                continue;
            }
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.leftPos + ContainerArcaneWorkbench.XX[i] + 7.5F, this.topPos + ContainerArcaneWorkbench.YY[i] + 8.0F);
            graphics.pose().rotate((i * 60 + this.minecraft.player.tickCount % 360 + a) * Mth.DEG_TO_RAD);
            graphics.pose().scale(0.5F, 0.5F);
            // MOJANG_LOGO is the vanilla GUI pipeline with 1.12's additive glow blend (SRC_ALPHA, ONE)
            graphics.blit(RenderPipelines.MOJANG_LOGO, TEX, -32, -32, 192.0F, 0.0F, 64, 64, 256, 256,
                    ARGB.color(84, InventoryArcaneWorkbench.CRYSTALS.get(i).getColor()));
            graphics.pose().popMatrix();
        }
    }

    /** 1.12 showed no titles, only the vis readout (half size) above the result. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.smallText(graphics, this.menu.getVisAvailable() + " " + Component.translatable("workbench.available").getString(),
                46, this.menu.hasEnoughVis() ? 0xFF6E6E6E : 0xFFEE6E6E);
        if (this.menu.getVisCost() > 0) {
            int discount = (int) (CasterManager.getTotalVisDiscount(this.minecraft.player) * 100.0F);
            this.smallText(graphics, this.menu.getVisCost() + " " + Component.translatable("workbench.cost").getString()
                    + (discount > 0 ? " (" + discount + "% " + Component.translatable("workbench.discount").getString() + ")" : ""), 38, 0xFFC0FFFF);
        }
    }

    private void smallText(GuiGraphicsExtractor graphics, String text, int y, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(168.0F, y);
        graphics.pose().scale(0.5F, 0.5F);
        graphics.text(this.font, text, -this.font.width(text) / 2, 0, color, false);
        graphics.pose().popMatrix();
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractSlots(graphics, mouseX, mouseY);
        if (!this.menu.hasEnoughVis()) {
            graphics.fill(160, 64, 176, 80, 0xA0202020); // result shown but out of reach
        }
    }
}
