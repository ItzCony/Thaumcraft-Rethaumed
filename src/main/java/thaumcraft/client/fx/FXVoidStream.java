package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import thaumcraft.client.lib.EnderShader;
import thaumcraft.client.lib.PolyCone;

/** Port of 1.12.2 FXVoidStream: a thread of stars from a flux rift to a void siphon. */
public class FXVoidStream extends FXParticle {
    private static final SingleQuadParticle.Layer GLOW = new SingleQuadParticle.Layer(true, EnderShader.STARS, EnderShader.ADDITIVE);
    private static final SingleQuadParticle.Layer CORE = new SingleQuadParticle.Layer(true, EnderShader.STARS, EnderShader.SOLID);
    private static final int SIDES = 3;
    private static final int LENGTH = 40;

    private record Knot(double size, Vector3d at) {}

    private final Vector3d start;
    private final Vector3d target;
    private final int seed;
    private final List<Knot> knots = new ArrayList<>();
    private int length = LENGTH;
    private Vector3d[] points = {};
    private double[] radii = {};

    public FXVoidStream(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, int seed, float scale) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.scale = (float) (scale * (1.0 + this.random.nextGaussian() * 0.15F));
        this.seed = seed;
        this.start = new Vector3d(x, y, z);
        this.target = new Vector3d(tx, ty, tz);
        this.lifetime = Math.max(1, (int) (Mth.sqrt((float) this.start.distanceSquared(this.target)) * 21.0F)) * 2;
        this.setParticleSpeed(Mth.sin(seed / 4.0F) * 0.025F, Mth.sin(seed / 3.0F) * 0.025F, Mth.sin(seed / 2.0F) * 0.025F);
        this.gravity = 0.2F;
        this.knots.add(new Knot(0.0, new Vector3d(0.0, 0.0, 0.001)));
        this.knots.add(new Knot(0.0, new Vector3d(0.0, 0.0, 0.001)));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(1);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime || this.length < 1) {
            this.remove();
            return;
        }
        this.yd += 0.01 * this.gravity;
        this.move(this.xd, this.yd, this.zd);
        double dx = this.target.x - this.x;
        double dy = this.target.y - this.y;
        double dz = this.target.z - this.z;
        double distance = Mth.sqrt((float) (dx * dx + dy * dy + dz * dz));
        double pull = 0.01 / Math.min(1.0, distance) / distance;
        this.xd = Mth.clamp((float) (this.xd * 0.985), -0.04F, 0.04F) + dx * pull + this.random.nextGaussian() * 0.015F;
        this.yd = Mth.clamp((float) (this.yd * 0.985), -0.04F, 0.04F) + dy * pull + this.random.nextGaussian() * 0.015F;
        this.zd = Mth.clamp((float) (this.zd * 0.985), -0.04F, 0.04F) + dz * pull + this.random.nextGaussian() * 0.015F;
        float size = this.scale * (0.75F + Mth.sin((this.seed + this.age) / 2.0F) * 0.25F);
        if (distance < 0.5) {
            float near = Mth.sin((float) (distance * (Math.PI / 2)));
            size *= near;
            this.scale *= near;
        }
        if (this.scale > 0.001) {
            this.knots.add(new Knot(size, new Vector3d(this.x, this.y, this.z).sub(this.start)));
        } else {
            this.length--;
        }
        if (this.knots.size() > this.length) {
            this.knots.removeFirst();
        }
        this.shape();
    }

    private void shape() {
        int size = this.knots.size();
        this.points = new Vector3d[size];
        this.radii = new double[size];
        for (int i = 0; i < size; i++) {
            Knot knot = this.knots.get(size - 1 - i);
            float at = i + this.age;
            this.points[i] = new Vector3d(knot.at).add(Mth.sin(at / 6.0F) * 0.01F, Mth.sin(at / 7.0F) * 0.01F, Mth.sin(at / 8.0F) * 0.01F);
            double radius = knot.size * (1.0F + Mth.sin(at / 3.0F) * 0.2F);
            if (i > size - 10) {
                radius *= Mth.cos((float) ((i - (size - 12)) / 10.0F * (Math.PI / 2)));
            }
            this.radii[i] = FXEssentiaStream.taper(i, this.scale, radius);
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        if (this.points.length <= 2) {
            return;
        }
        Vec3 eye = camera.position();
        Vector3f origin = new Vector3f((float) (this.start.x - eye.x), (float) (this.start.y - eye.y), (float) (this.start.z - eye.z));
        this.tube(state, GLOW, origin, 1.5);
        this.tube(state, CORE, origin, 0.5);
    }

    private void tube(FXRenderState state, SingleQuadParticle.Layer layer, Vector3f origin, double scale) {
        double[] scaled = new double[this.radii.length];
        for (int i = 0; i < scaled.length; i++) {
            scaled[i] = this.radii[i] * scale;
        }
        PolyCone.draw(this.points, scaled, SIDES, origin, 0.0F, 0.0F, (at, u, v, point) -> state.vertex(layer, at, EnderShader.time(), 0.0F, -1));
    }
}
