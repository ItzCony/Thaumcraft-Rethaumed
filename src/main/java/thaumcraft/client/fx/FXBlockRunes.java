package thaumcraft.client.fx;

import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Port of 1.12.2 FXBlockRunes: a rune that floats along one side of a block. */
public class FXBlockRunes extends FXParticle {
    private final Quaternionf rotation = Axis.YP.rotationDegrees(this.random.nextInt(4) * 90).rotateZ(Mth.HALF_PI);
    private final int rune = this.random.nextInt(16);
    private double offsetX = this.random.nextFloat() * 0.2;
    private final double offsetY = -0.3 + this.random.nextFloat() * 0.6;

    public FXBlockRunes(ClientLevel level, double x, double y, double z, float r, float g, float b, int duration) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.setColor(r == 0.0F ? 1.0F : r, g, b);
        this.lifetime = 3 * duration;
        this.scale = (float) (1.0 + this.random.nextGaussian() * 0.1F);
        this.alpha = 0.0F;
    }

    public void setScale(float scale) {
        this.scale = scale;
    }

    public void setOffsetX(double offset) {
        this.offsetX = offset;
    }

    public void setGravity(float gravity) {
        this.gravity = gravity;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        float threshold = this.lifetime / 5.0F;
        this.alpha = this.age <= threshold ? this.age / threshold : (float) (this.lifetime - this.age) / this.lifetime;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        this.yd -= 0.04 * this.gravity;
        this.setPos(this.x + this.xd, this.y + this.yd, this.z + this.zd);
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        Vector3f at = this.fromCamera(camera, partialTick);
        float half = 0.15F * this.scale;
        float u = this.rune / 64.0F;
        float v = 0.09375F;
        float cell = 0.015625F;
        int color = color(this.red, this.green, this.blue, this.alpha / 2.0F);
        this.corner(state, at, -half, half, u + cell, v + cell, color);
        this.corner(state, at, half, half, u + cell, v, color);
        this.corner(state, at, half, -half, u, v, color);
        this.corner(state, at, -half, -half, u, v + cell, color);
    }

    private void corner(FXRenderState state, Vector3f at, float x, float y, float u, float v, int color) {
        state.vertex(ParticleEngine.sheet(0), new Vector3f((float) this.offsetX + x, (float) this.offsetY + y, -0.51F).rotate(this.rotation).add(at), u, v, color);
    }
}
