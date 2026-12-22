package thaumcraft.client.fx;

import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Port of 1.12.2 FXPlane: a slash that flies from one place to another, seen from both sides. */
public class FXPlane extends FXParticle {
    private static final int LAYER = 0;
    private static final float CELL = 1.0F / 32.0F;

    private final Quaternionf rotation;

    public FXPlane(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, int life) {
        super(level, x, y, z, (tx - x) / life, (ty - y) / life, (tz - z) / life);
        this.lifetime = life;
        this.alpha = 0.0F;
        double dx = tx - x;
        double dz = tz - z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float yaw = 0.0F;
        float pitch = 0.0F;
        if (flat >= 1.0E-7) {
            yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            pitch = (float) -(Mth.atan2(ty - y, flat) * Mth.RAD_TO_DEG);
        }
        this.rotation = new Quaternionf()
                .mul(Axis.YP.rotationDegrees(90.0F - yaw))
                .mul(Axis.ZP.rotationDegrees(90.0F + pitch))
                .mul(Axis.YP.rotationDegrees((float) (this.random.nextGaussian() * 20.0)))
                .rotateAxis(Mth.PI, 1.0F, 1.0F, 0.0F); // 1.12 had the picture lie on its diagonal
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
        this.x += this.xd;
        this.y += this.yd;
        this.z += this.zd;
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float life = (this.age + partialTick) / this.lifetime;
        float u = (22 + Math.round(life * 8.0F)) * CELL;
        float v = 10 * CELL;
        Vector3f at = this.fromCamera(camera, partialTick);
        square(state, ParticleEngine.sheet(LAYER), at, this.rotation, 0.5F * this.scale * (0.5F + life), u, v, u + CELL, v + CELL,
                color(this.red, this.green, this.blue, this.alpha / 2.0F), LightCoordsUtil.FULL_BRIGHT);
    }
}
