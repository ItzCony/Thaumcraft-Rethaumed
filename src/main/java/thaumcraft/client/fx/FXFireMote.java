package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;

/** Port of 1.12.2 FXFireMote: a spinning glow that shrinks and fades. */
public class FXFireMote extends FXParticle {
    private final float baseScale;
    private final int layer;
    private float baseAlpha = 1.0F;

    public FXFireMote(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, float r, float g, float b, float scale, int layer) {
        super(level, x, y, z, xd, yd, zd);
        this.layer = layer;
        this.setColor(r > 1.0F ? r / 255.0F : r, g > 1.0F ? g / 255.0F : g, b > 1.0F ? b / 255.0F : b);
        this.lifetime = 16;
        this.scale = scale;
        this.baseScale = scale;
        this.angle = Mth.TWO_PI;
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.random.nextInt(6) == 0) {
            this.age++;
        }
        if (this.age >= this.lifetime) {
            this.remove();
        }
        float life = (float) this.age / this.lifetime;
        this.scale = this.baseScale - this.baseScale * life;
        this.baseAlpha = 1.0F - life;
        this.angleO = this.angle++;
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        this.cell(state, this.layer, camera, partialTick, 0.1F * this.scale, 7, color(this.red, this.green, this.blue, this.alpha * this.baseAlpha));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(this.layer);
    }
}
