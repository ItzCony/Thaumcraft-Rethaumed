package thaumcraft.client.gui.plugins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import thaumcraft.client.gui.GuiUtil;

/** Port of 1.12.2 GuiImageButton: a tinted piece of a texture with small text, placed by its middle. */
public class GuiImageButton extends AbstractButton {
    private final Identifier loc;
    private final int lx;
    private final int ly;
    private final int ww;
    private final int hh;
    private final int color;
    private final Runnable action;

    public GuiImageButton(int x, int y, int width, int height, Component text, Identifier loc, int lx, int ly, int ww, int hh, int color, Runnable action) {
        super(x - width / 2, y - height / 2, width, height, text);
        this.loc = loc;
        this.lx = lx;
        this.ly = ly;
        this.ww = ww;
        this.hh = hh;
        this.color = color;
        this.action = action;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int x = this.getX() + this.getWidth() / 2;
        int y = this.getY() + this.getHeight() / 2;
        float bright = !this.active ? 0.5F : this.isHovered() ? 1.0F : 0.9F;
        GuiUtil.rect(g, this.loc, x - this.ww / 2, y - this.hh / 2, this.lx, this.ly, this.ww, this.hh, ARGB.colorFromFloat(this.active ? 1.0F : 0.9F,
                bright * ARGB.redFloat(this.color), bright * ARGB.greenFloat(this.color), bright * ARGB.blueFloat(this.color)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.5F, 0.5F);
        g.centeredText(Minecraft.getInstance().font, this.getMessage(), 0, -4, this.isHovered() ? 0xFFFFFFA0 : 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
