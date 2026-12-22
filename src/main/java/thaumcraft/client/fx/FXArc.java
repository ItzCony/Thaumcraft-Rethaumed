package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;

/** Port of 1.12.2 FXArc: a bolt of lightning thrown in an arc, which leaves sparks behind. */
public class FXArc extends FXParticle {
    private static final SingleQuadParticle.Layer BEAM =
            ParticleEngine.litAdditive(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/beamh.png"));
    private static final double GRAVITY = 0.115;
    private static final double NOISE = 0.25;
    private static final int LIGHT = 220;
    private static final float SIZE = 0.125F;

    private final List<Vec3> points = new ArrayList<>();
    private final float length;

    public FXArc(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, float r, float g, float b, double height) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.setColor(r, g, b);
        this.setSize(0.02F, 0.02F);
        this.lifetime = 3;
        Vec3 end = new Vec3(tx - x, ty - y, tz - z);
        this.length = (float) end.length();
        Vec3 speed = velocity(end, height);
        double near = speed.lengthSqr();
        Vec3 at = Vec3.ZERO;
        this.points.add(at);
        for (int i = 0; end.distanceToSqr(at) > near && i < 50; i++) {
            at = at.add(speed);
            Vec3 point = at.add(this.noise(), this.noise(), this.noise());
            this.points.add(point);
            this.spark(point.add(x, y, z));
            speed = speed.subtract(0.0, GRAVITY / 1.9, 0.0);
        }
        this.points.add(end);
    }

    private double noise() {
        return (this.random.nextDouble() - this.random.nextDouble()) * NOISE;
    }

    private void spark(Vec3 at) {
        FXGeneric fx = new FXGeneric(this.level, at.x, at.y, at.z, 0.0, 0.0, 0.0);
        int age = 30 + this.random.nextInt(20);
        fx.setMaxAge(age);
        fx.setColor(Mth.clamp(this.red * 3.0F, 0.0F, 1.0F), Mth.clamp(this.green * 3.0F, 0.0F, 1.0F), Mth.clamp(this.blue * 3.0F, 0.0F, 1.0F),
                this.random.nextFloat(), this.random.nextFloat(), this.random.nextFloat());
        float[] alphas = new float[6 + this.random.nextInt(age / 3)];
        for (int i = 1; i < alphas.length - 1; i++) {
            alphas[i] = this.random.nextFloat();
        }
        alphas[0] = 1.0F;
        fx.setAlpha(alphas);
        boolean star = this.random.nextFloat() < 0.2;
        fx.setParticles(star ? 320 : 512, 16, 1);
        fx.setLoop(true);
        fx.setGravity(star ? 0.0F : 0.125F);
        fx.setScale(0.5F, 0.125F);
        fx.setLayer(0);
        fx.setSlowDown(0.995);
        fx.setRandomMovementScale(0.0025F, 0.001F, 0.0025F);
        ParticleEngine.addEffectWithDelay(fx, 2 + this.random.nextInt(3));
    }

    /** 1.12 Utils.calculateVelocity from the origin; not a number straight up or down, where the bolt is then a straight line. */
    private static Vec3 velocity(Vec3 to, double height) {
        double way = Math.sqrt(to.x * to.x + to.z * to.z);
        double top = Math.max(height, to.y + height);
        double a = -way * way / (4.0 * top);
        double slope = -way / (2.0 * a) - Math.sqrt(way * way + 4.0 * a * to.y) / (2.0 * a);
        double up = Math.sqrt(top * GRAVITY);
        double along = up / slope;
        return new Vec3(along * to.x / way, up, along * to.z / way);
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
        Vector3f at = this.fromCamera(camera, partialTick);
        int color = color(this.red, this.green, this.blue, 1.0F - (this.age + partialTick) / this.lifetime);
        this.ribbon(state, at, new Vector3f(0.0F, SIZE, 0.0F), color);
        this.ribbon(state, at, new Vector3f(SIZE, 0.0F, SIZE), color);
    }

    private void ribbon(FXRenderState state, Vector3f at, Vector3f side, int color) {
        for (int i = 0; i + 1 < this.points.size(); i++) {
            Vector3f from = this.points.get(i).toVector3f().add(at);
            Vector3f to = this.points.get(i + 1).toVector3f().add(at);
            float u0 = i / this.length;
            float u1 = (i + 1) / this.length;
            state.vertex(BEAM, new Vector3f(from).sub(side), u0, 1.0F, color, LIGHT);
            state.vertex(BEAM, new Vector3f(from).add(side), u0, 0.0F, color, LIGHT);
            state.vertex(BEAM, new Vector3f(to).add(side), u1, 0.0F, color, LIGHT);
            state.vertex(BEAM, new Vector3f(to).sub(side), u1, 1.0F, color, LIGHT);
        }
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.litGroup();
    }
}
