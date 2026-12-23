package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Blocks;
import thaumcraft.common.container.ContainerConstruct;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;

/** Port of 1.12.2 GuiTurretBasic, GuiTurretAdvanced and GuiArcaneBore. */
public class GuiConstruct extends AbstractContainerScreen<ContainerConstruct> {
    private static final int TOGGLES = 4;
    private static final int TOGGLE_X = 90;
    private static final int TOGGLE_Y = 13;
    private static final int TOGGLE_STEP = 14;
    private static final int TOGGLE_SIZE = 8;
    private static final int TEXT = 0xFFFFFFFF;

    private final Identifier texture;

    public GuiConstruct(ContainerConstruct menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 175, 232);
        this.texture = GuiUtil.texture(menu.construct instanceof EntityArcaneBore ? "gui/gui_arcanebore"
                : menu.construct instanceof EntityTurretCrossbowAdvanced ? "gui/gui_turret_advanced" : "gui/gui_turret_basic");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        GuiUtil.rect(graphics, this.texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        int health = (int) (39.0F * (this.menu.construct.getHealth() / this.menu.construct.getMaxHealth()));
        GuiUtil.rect(graphics, this.texture, this.leftPos + this.menu.construct.getSlotX() - 12, this.topPos + 59, 192, 48, health, 6);
        if (this.menu.construct instanceof EntityTurretCrossbowAdvanced turret) {
            for (int i = 0; i < TOGGLES; i++) {
                int y = this.topPos + TOGGLE_Y + TOGGLE_STEP * i;
                GuiUtil.rect(graphics, this.texture, this.leftPos + TOGGLE_X, y, 192, turret.isTargeting(i) ? 24 : 16, TOGGLE_SIZE, TOGGLE_SIZE);
                graphics.text(this.font, Component.translatable("button.turretfocus." + (i + 1)), this.leftPos + TOGGLE_X + 12, y, TEXT, true);
            }
        } else if (this.menu.construct instanceof EntityArcaneBore bore) {
            this.extractBore(graphics, bore);
        }
    }

    private void extractBore(GuiGraphicsExtractor graphics, EntityArcaneBore bore) {
        if (EntityArcaneBore.isWornOut(bore.getMainHandItem())) {
            GuiUtil.rect(graphics, this.texture, this.leftPos + 80, this.topPos + 29, 240, 0, 16, 16);
        }
        this.line(graphics, "Width: " + (1 + bore.getDigRadius() * 2), 0, 0, TEXT);
        this.line(graphics, "Depth: " + bore.getDigDepth(), 64, 0, TEXT);
        this.line(graphics, "Speed: +" + bore.getDigSpeed(Blocks.STONE.defaultBlockState()), 0, 10, TEXT);
        int refining = bore.getRefining();
        int fortune = bore.getFortune();
        int y = 34;
        if (refining > 0) {
            this.line(graphics, "Refining " + refining, 4, y, 0xFFC0C0C0);
            y += 9;
        }
        if (fortune > 0) {
            this.line(graphics, "Fortune " + fortune, 4, y, 0xFFEEC64A);
            y += 9;
        }
        if (bore.hasSilkTouch()) {
            this.line(graphics, "Silk Touch", 4, y, 0xFF8080FF);
            y += 9;
        }
        if (y > 34) {
            this.line(graphics, "Other properties:", 0, 24, TEXT);
        }
    }

    private void line(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        GuiUtil.text(graphics, text, this.leftPos + 124 + x / 2.0F, this.topPos + 18 + y / 2.0F, 0.5F, color, false, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int i = 0; event.button() == 0 && this.menu.construct instanceof EntityTurretCrossbowAdvanced && i < TOGGLES; i++) {
            if (GuiUtil.inside(this.leftPos + TOGGLE_X, this.topPos + TOGGLE_Y + TOGGLE_STEP * i, TOGGLE_SIZE, TOGGLE_SIZE, event.x(), event.y())) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i + 1);
                GuiUtil.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}
}
