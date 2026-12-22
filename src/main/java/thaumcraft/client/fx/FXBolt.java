package thaumcraft.client.fx;

import java.util.Arrays;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3d;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.PolyCone;

/** Port of 1.12.2 FXBolt: a crooked bolt between two points, there for a moment. */
public class FXBolt extends FXParticle {
    private static final int LAYER = 0;
    private static final SingleQuadParticle.Layer ESSENTIA =
            ParticleEngine.layer(LAYER, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/essentia.png"));
    private static final int SIDES = 5;

    private final Vector3d end;
    private final float width;
    private final float length;
    private final float phase;
    private final long seed;

    public FXBolt(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, float r, float g, float b, float width) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.setColor(r, g, b);
        this.setSize(0.02F, 0.02F);
        this.end = new Vector3d(tx - x, ty - y, tz - z);
        this.width = width;
        this.lifetime = 3;
        this.length = (float) (this.end.length() * Math.PI);
        this.phase = (float) (this.random.nextInt(50) * Math.PI);
        this.seed = this.random.nextInt(1000);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        int steps = (int) this.length;
        if (steps < 3) {
            return;
        }
        Random shape = new Random(this.seed);
        Vector3d[] points = new Vector3d[steps];
        double[] radii = new double[steps];
        Arrays.fill(radii, this.width / 10.0);
        points[0] = new Vector3d();
        points[steps - 1] = this.end;
        float swing = (this.age + partialTick) / 10.0F;
        for (int i = 1; i < steps - 1; i++) {
            float way = i * (this.length / steps) + this.phase;
            points[i] = new Vector3d(this.end).mul((double) i / steps).add(Mth.sin(way / 4.0F) * swing, Mth.sin(way / 3.0F) * swing, Mth.sin(way / 2.0F) * swing)
                    .add((shape.nextFloat() - shape.nextFloat()) * 0.1F, (shape.nextFloat() - shape.nextFloat()) * 0.1F, (shape.nextFloat() - shape.nextFloat()) * 0.1F);
            if (shape.nextInt(4) == 0) {
                radii[i] *= 1.0F - this.age * 0.25F;
            }
        }
        int color = color(this.red, this.green, this.blue, Mth.clamp(1.0F - (float) this.age / this.lifetime, 0.1F, 1.0F));
        PolyCone.draw(points, radii, SIDES, this.fromCamera(camera, partialTick), 0.0F, 1.0F, (at, u, v, _) -> state.vertex(ESSENTIA, at, u, v, color));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(LAYER);
    }
}
