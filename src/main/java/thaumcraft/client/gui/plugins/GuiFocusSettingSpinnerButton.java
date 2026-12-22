package thaumcraft.client.gui.plugins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.client.gui.GuiUtil;

/** Port of 1.12.2 GuiFocusSettingSpinnerButton: the value of a setting between two arrows. */
public class GuiFocusSettingSpinnerButton extends AbstractWidget {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_base");
    private static final int ARROW = 10;

    private final NodeSetting setting;
    private final Runnable onChange;

    /** @param width without the arrow on the right */
    public GuiFocusSettingSpinnerButton(int x, int y, int width, NodeSetting setting, Runnable onChange) {
        super(x, y, width + ARROW, ARROW, setting.getLocalizedName());
        this.setting = setting;
        this.onChange = onChange;
    }

    private boolean isArrow(double mouseX) {
        return mouseX < this.getX() + ARROW || mouseX >= this.getRight() - ARROW;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY) && this.isArrow(mouseX);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (event.x() < this.getX() + ARROW) {
            this.setting.decrement();
        } else {
            this.setting.increment();
        }
        this.onChange.run();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int color = this.isHovered() ? GuiUtil.WHITE : ARGB.gray(0.9F);
        GuiUtil.rect(g, TEX, this.getX(), this.getY(), 20, 0, ARROW, ARROW, color);
        GuiUtil.rect(g, TEX, this.getRight() - ARROW, this.getY(), 30, 0, ARROW, ARROW, color);
        Font font = Minecraft.getInstance().font;
        Component value = this.setting.getValueText();
        g.text(font, value, this.getX() + this.width / 2 - font.width(value) / 2, this.getY() + 1, GuiUtil.WHITE, true);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
