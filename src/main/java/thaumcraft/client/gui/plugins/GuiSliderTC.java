package thaumcraft.client.gui.plugins;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import thaumcraft.client.gui.GuiUtil;

/** Port of 1.12.2 GuiSliderTC: a scrollbar with a value between two others. */
public class GuiSliderTC extends AbstractWidget {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_base");
    private static final int KNOB = 8;

    private final float min;
    private float max;
    private final boolean vertical;
    private final FloatConsumer onChange;
    /** From 0 to 1. */
    private float position;

    public GuiSliderTC(int x, int y, int width, int height, float min, float max, float value, boolean vertical, FloatConsumer onChange) {
        super(x, y, width, height, Component.empty());
        this.min = min;
        this.max = max;
        this.vertical = vertical;
        this.onChange = onChange;
        this.setValue(value);
    }

    public float getMin() {
        return this.min;
    }

    public float getMax() {
        return this.max;
    }

    public void setMax(float max) {
        this.max = max;
    }

    /** Moves the knob without telling anyone. */
    public void setValue(float value) {
        this.position = this.max > this.min ? Mth.clamp((value - this.min) / (this.max - this.min), 0.0F, 1.0F) : 0.0F;
    }

    private void moveTo(MouseButtonEvent event) {
        double at = this.vertical ? (event.y() - (this.getY() + KNOB / 2)) / (this.height - KNOB)
                : (event.x() - (this.getX() + KNOB / 2)) / (this.width - KNOB);
        this.position = (float) Mth.clamp(at, 0.0, 1.0);
        this.onChange.accept(this.min + (this.max - this.min) * this.position);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.moveTo(event);
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        this.moveTo(event);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.pose().pushMatrix();
        if (this.vertical) {
            g.pose().translate(this.getX() + 2, this.getY());
            g.pose().scale(1.0F, this.height / 32.0F);
            GuiUtil.rect(g, TEX, 0, 0, 240, 176, 4, 32);
        } else {
            g.pose().translate(this.getX(), this.getY() + 2);
            g.pose().scale(this.width / 32.0F, 1.0F);
            GuiUtil.rect(g, TEX, 0, 0, 208, 176, 32, 4);
        }
        g.pose().popMatrix();
        GuiUtil.rect(g, TEX, this.vertical ? this.getX() : this.getX() + (int) (this.position * (this.width - KNOB)),
                this.vertical ? this.getY() + (int) (this.position * (this.height - KNOB)) : this.getY(), 20, 20, KNOB, KNOB);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
