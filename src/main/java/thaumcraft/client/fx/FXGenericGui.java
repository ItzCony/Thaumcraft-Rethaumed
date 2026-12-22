package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** Port of 1.12.2 FXGenericGui: a particle over the interface, placed in pixels. */
public class FXGenericGui extends FXGeneric {
    private static final int SHEET = 1024;

    private final boolean inGame = Minecraft.getInstance().screen == null;

    public FXGenericGui(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.inGame && Minecraft.getInstance().screen == null) {
            this.remove();
        }
    }

    void render(GuiGraphicsExtractor graphics, float partialTick) {
        this.updateFrame();
        int cell = SHEET / this.gridSize;
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) Mth.lerp((double) partialTick, this.xo, this.x), (float) Mth.lerp((double) partialTick, this.yo, this.y));
        graphics.pose().rotate(Mth.lerp(partialTick, this.angleO, this.angle));
        graphics.pose().scale(0.1F * this.scale);
        // upside down, as in 1.12
        graphics.blit(ParticleEngine.GUI_ADDITIVE, ParticleEngine.TEXTURE, -1, -1, (this.index % this.gridSize + 1) * cell, (this.index / this.gridSize + 1) * cell,
                2, 2, -cell, -cell, SHEET, SHEET, this.colorAt(partialTick));
        graphics.pose().popMatrix();
    }
}
