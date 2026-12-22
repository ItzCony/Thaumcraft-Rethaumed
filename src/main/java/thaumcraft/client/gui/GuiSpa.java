package thaumcraft.client.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;
import thaumcraft.common.container.ContainerSpa;
import thaumcraft.common.tiles.devices.TileSpa;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiSpa. */
public class GuiSpa extends AbstractContainerScreen<ContainerSpa> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_spa");
    private static final int TANK_HEIGHT = 48;

    private final TileSpa spa;

    public GuiSpa(ContainerSpa menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.spa = menu.tile;
    }

    private FluidStack fluid() {
        return this.spa.tank.getResource(0).toStack(this.spa.tank.getAmountAsInt(0));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(graphics, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);
        GuiUtil.rect(graphics, TEX, x + 89, y + 35, 208, this.spa.getMix() ? 16 : 32, 8, 8);
        FluidStack fluid = this.fluid();
        if (!fluid.isEmpty()) {
            var model = this.minecraft.getModelManager().getFluidStateModelSet().get(fluid.getFluid().defaultFluidState());
            int color = model.fluidTintSource() == null ? GuiUtil.WHITE : ARGB.opaque(model.fluidTintSource().colorAsStack(fluid));
            for (int i = 0; i < 6; i++) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, model.stillMaterial().sprite(), x + 107, y + 15 + i * 8, 8, 8, color);
            }
            GuiUtil.rect(graphics, TEX, x + 107, y + 15, 107, 15, 10, (int) (TANK_HEIGHT - (float) TANK_HEIGHT * fluid.getAmount() / TileSpa.CAPACITY));
        }
        GuiUtil.rect(graphics, TEX, x + 106, y + 11, 232, 0, 10, 55);
        if (!fluid.isEmpty() && GuiUtil.inside(x + 104, y + 10, 10, 55, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(fluid.getHoverName(), Component.literal(fluid.getAmount() + " mb")), mouseX, mouseY);
        } else if (GuiUtil.inside(x + 88, y + 34, 10, 10, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable("text.spa.mix." + this.spa.getMix())), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        if (GuiUtil.inside(this.leftPos + 89, this.topPos + 35, 8, 8, event.x(), event.y())) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ContainerSpa.BUTTON_MIX);
            GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
            return true;
        }
        return handled;
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
