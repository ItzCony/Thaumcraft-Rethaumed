package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;

/** Port of 1.12.2 FXSlimyBubble: swells on the surface, wobbles and bursts. */
public class FXSlimyBubble extends FXParticle {
    private static final int LAYER = 1;
    /** The cells of the sheet are counted 16 to a row here. */
    private int frame = 144;

    public FXSlimyBubble(ClientLevel level, double x, double y, double z, float scale) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.xd = this.yd = this.zd = 0.0;
        this.scale = scale;
        this.lifetime = 15 + this.random.nextInt(5);
        this.setSize(0.01F, 0.01F);
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        if (this.age - 1 < 6) {
            this.frame = 144 + this.age / 2;
            if (this.age == 5) {
                this.y += 0.1;
            }
        } else if (this.age < this.lifetime - 4) {
            this.yd += 0.005;
            this.frame = 147 + this.age % 4 / 2;
        } else {
            this.yd /= 2.0;
            this.frame = 150 - (this.lifetime - this.age) / 2;
        }
        this.y += this.yd;
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float u = this.frame % 16 / 64.0F;
        float v = this.frame / 16 / 64.0F;
        square(state, ParticleEngine.sheet(LAYER), this.fromCamera(camera, partialTick), this.facing(camera, partialTick), this.scale,
                u, v, u + 0.015625F, v + 0.015625F, color(this.red, this.green, this.blue, this.alpha), this.getLightCoords(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(LAYER);
    }
}
