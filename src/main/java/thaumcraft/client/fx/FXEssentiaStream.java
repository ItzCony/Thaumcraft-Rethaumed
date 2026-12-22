package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.PolyCone;
import thaumcraft.common.blocks.essentia.BlockEssentiaTransport;

/**
 * Port of 1.12.2 FXEssentiaStream: a stream of essentia that feels its way to a target and then runs dry. The tube is what the
 * GLE library made of it (glePolyCone with angle joins and caps).
 */
public class FXEssentiaStream extends FXParticle {
    private static final SingleQuadParticle.Layer ESSENTIA =
            ParticleEngine.layer(1, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/essentia.png"));
    private static final int SIDES = 8;
    private static final float SLICE = 0.075F;

    /** The streams by their ends and colour: more of the same makes a running stream longer. */
    private static final Map<String, FXEssentiaStream> RUNNING = new HashMap<>();

    private record Knot(double size, Vector3d at) {}

    private final Vector3d start;
    private final Vector3d target;
    private final int count;
    private final String key;
    private final List<Knot> knots = new ArrayList<>();
    private int length;
    /** The age at which it reached the target; its texture flows since. */
    private int growing = -1;
    private Vector3d[] points = {};
    private int[] colors = {};
    private double[] radii = {};

    public FXEssentiaStream(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, int count, int color, float scale,
            int extend, double my) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.scale = (float) (scale * (1.0 + this.random.nextGaussian() * 0.15F));
        this.length = Math.max(20, extend);
        this.count = count;
        this.target = new Vector3d(tx, ty, tz);
        BlockPos from = BlockPos.containing(x, y, z);
        BlockPos to = BlockPos.containing(tx, ty, tz);
        BlockState state = level.getBlockState(from);
        if (state.getBlock() instanceof BlockEssentiaTransport) {
            Vec3i face = state.getValue(BlockEssentiaTransport.FACING).getUnitVec3i();
            this.setPos(this.x + face.getX() * 0.05F, this.y + face.getY() * 0.05F, this.z + face.getZ() * 0.05F);
        }
        this.start = new Vector3d(this.x, this.y, this.z);
        this.lifetime = Math.max(1, (int) (Mth.sqrt((float) this.start.distanceSquared(this.target)) * 21.0F));
        this.key = from.asLong() + "" + to.asLong() + color;
        FXEssentiaStream running = RUNNING.get(this.key);
        if (running != null && running.level == level && running.isAlive() && running.knots.size() < running.length) {
            running.length += Math.max(extend, 5);
            running.lifetime += Math.max(extend, 5);
            this.lifetime = 0;
        } else {
            RUNNING.put(this.key, this);
        }
        this.setParticleSpeed(Mth.sin(count / 4.0F) * 0.015F, my + Mth.sin(count / 3.0F) * 0.015F, Mth.sin(count / 2.0F) * 0.015F);
        this.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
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
            RUNNING.computeIfPresent(this.key, (key, stream) -> stream.isAlive() ? stream : null);
            return;
        }
        this.yd += 0.01 * this.gravity;
        this.move(this.xd, this.yd, this.zd);
        double dx = this.target.x - this.x;
        double dy = this.target.y - this.y;
        double dz = this.target.z - this.z;
        double distance = Mth.sqrt((float) (dx * dx + dy * dy + dz * dz));
        double pull = 0.01 / Math.min(1.0, distance) / distance;
        this.xd = Mth.clamp((float) (this.xd * 0.985), -0.05F, 0.05F) + dx * pull;
        this.yd = Mth.clamp((float) (this.yd * 0.985), -0.05F, 0.05F) + dy * pull;
        this.zd = Mth.clamp((float) (this.zd * 0.985), -0.05F, 0.05F) + dz * pull;
        float size = this.scale * (0.75F + Mth.sin((this.count + this.age) / 2.0F) * 0.25F);
        if (distance < 1.0) {
            float near = Mth.sin((float) (distance * (Math.PI / 2)));
            size *= near;
            this.scale *= near;
        }
        if (this.scale > 0.001) {
            this.knots.add(new Knot(size, new Vector3d(this.x, this.y, this.z).sub(this.start)));
        } else {
            if (this.growing < 0) {
                this.growing = this.age;
            }
            this.length--;
            this.drop(this.target.x + this.random.nextGaussian() * 0.075F, this.target.y + this.random.nextGaussian() * 0.075F,
                    this.target.z + this.random.nextGaussian() * 0.075F);
        }
        if (this.knots.size() > this.length) {
            this.knots.removeFirst();
        }
        this.shape();
        if (this.knots.size() > 2 && this.random.nextBoolean()) {
            int i = this.random.nextInt(3);
            if (this.random.nextBoolean()) {
                i = this.knots.size() - 2;
            }
            Vector3d at = this.knots.get(i).at;
            this.drop(at.x + this.start.x, at.y + this.start.y, at.z + this.start.z);
        }
    }

    private void drop(double x, double y, double z) {
        FXDispatcher.INSTANCE.essentiaDropFx(x, y, z, this.red, this.green, this.blue, 0.5F);
    }

    /** Sways the knots, the newest first, and thins the stream out at both ends. */
    private void shape() {
        int size = this.knots.size();
        this.points = new Vector3d[size];
        this.colors = new int[size];
        this.radii = new double[size];
        for (int i = 0; i < size; i++) {
            Knot knot = this.knots.get(size - 1 - i);
            float at = i + this.age;
            this.points[i] = new Vector3d(knot.at).add(Mth.sin(at / 6.0F) * 0.03F, Mth.sin(at / 7.0F) * 0.03F, Mth.sin(at / 8.0F) * 0.03F);
            double radius = knot.size * (1.0F + Mth.sin(at / 3.0F) * 0.2F);
            if (i > size - 10) {
                radius *= Mth.cos((float) ((i - (size - 12)) / 10.0F * (Math.PI / 2)));
            }
            this.radii[i] = taper(i, this.scale, radius);
            float shade = 1.0F - Mth.sin(at / 2.0F) * 0.1F;
            this.colors[i] = color(this.red * shade, this.green * shade, this.blue * shade, 1.0F);
        }
    }

    /** How thick the i-th point from the front is. */
    static double taper(int i, double scale, double radius) {
        return switch (i) {
            case 0, 1 -> 0.0;
            case 2 -> (scale * 0.5 + radius) / 2.0;
            case 3 -> (scale + radius) / 2.0;
            case 4 -> (scale + radius * 2.0) / 3.0;
            default -> radius;
        };
    }

    // ------------------------------------------------------------------ tube

    /** The first and the last point only tell the direction of the ends. */
    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        Vector3d[] p = this.points;
        if (p.length <= 2) {
            return;
        }
        Vec3 eye = camera.position();
        Vector3f origin = new Vector3f((float) (this.start.x - eye.x), (float) (this.start.y - eye.y), (float) (this.start.z - eye.z));
        float v = this.growing < 0 ? 0.0F : SLICE * (this.age - this.growing + partialTick);
        PolyCone.draw(p, this.radii, SIDES, origin, v, SLICE, (at, u, w, point) -> state.vertex(ESSENTIA, at, u, w, this.colors[point]));
    }
}
