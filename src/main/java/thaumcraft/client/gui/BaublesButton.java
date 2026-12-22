package thaumcraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.network.BaublesInventoryPayload;

/** Port of GuiBaublesButton and GuiEvents of Baubles 1.5.2: the ring by the picture of the player leads to the other inventory. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public class BaublesButton extends AbstractWidget {
    private static final int SIZE = 10;

    private final AbstractContainerScreen<?> parent;

    private BaublesButton(AbstractContainerScreen<?> parent) {
        super(parent.getGuiLeft() + 64, parent.getGuiTop() + 9, SIZE, SIZE, Component.translatable(parent instanceof InventoryScreen ? "button.baubles" : "button.normal"));
        this.parent = parent;
    }

    @SubscribeEvent
    static void onInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof GuiPlayerExpanded) {
            event.addListener(new BaublesButton((AbstractContainerScreen<?>) event.getScreen()));
        }
    }

    /** The recipe book moves the inventory. */
    @Override
    public int getX() {
        return this.parent == null ? super.getX() : this.parent.getGuiLeft() + 64;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (this.parent instanceof InventoryScreen) {
            ClientPacketDistributor.sendToServer(new BaublesInventoryPayload(true));
        } else {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new InventoryScreen(mc.player));
            mc.player.containerMenu = mc.player.inventoryMenu;
            ClientPacketDistributor.sendToServer(new BaublesInventoryPayload(false));
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        GuiUtil.rect(graphics, GuiPlayerExpanded.TEX, this.getX(), this.getY(), this.isHovered() ? 210 : 200, 48, SIZE, SIZE);
        if (this.isHovered()) {
            graphics.nextStratum();
            graphics.centeredText(Minecraft.getInstance().font, this.getMessage(), this.getX() + 5, this.getY() + SIZE, GuiUtil.WHITE);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
