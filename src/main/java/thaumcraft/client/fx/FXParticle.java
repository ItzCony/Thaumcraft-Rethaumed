package thaumcraft.client.fx;

import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What the particles of {@link ParticleEngine} share: the fields and the movement of the 1.12 Particle. */
abstract class FXParticle extends Particle {
    /** Half the side of the square, in tenths of a block. */
    protected float scale = 1.0F;
    protected float red = 1.0F;
    protected float green = 1.0F;
    protected float blue = 1.0F;
    protected float alpha = 1.0F;
    protected float angle;
    protected float angleO;

    protected FXParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z);
        this.setParticleSpeed(xd, yd, zd);
    }

    abstract void extract(FXRenderState state, Camera camera, float partialTick);

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(0);
    }

    public void setColor(float r, float g, float b) {
        this.red = r;
        this.green = g;
        this.blue = b;
    }

    /** 1.12 Particle.move: what touches the ground keeps sliding, where it would stop for good today. */
    @Override
    public void move(double xa, double ya, double za) {
        Vec3 way = new Vec3(xa, ya, za);
        if (this.hasPhysics) {
            way = Entity.collideBoundingBox(null, way, this.getBoundingBox(), this.level, List.of());
        }
        this.setBoundingBox(this.getBoundingBox().move(way));
        this.setLocationFromBoundingbox();
        this.onGround = ya != way.y && ya < 0.0;
        if (xa != way.x) {
            this.xd = 0.0;
        }
        if (za != way.z) {
            this.zd = 0.0;
        }
    }

    protected final Vector3f fromCamera(Camera camera, float partialTick) {
        Vec3 eye = camera.position();
        return new Vector3f((float) (Mth.lerp((double) partialTick, this.xo, this.x) - eye.x),
                (float) (Mth.lerp((double) partialTick, this.yo, this.y) - eye.y), (float) (Mth.lerp((double) partialTick, this.zo, this.z) - eye.z));
    }

    /** Facing the camera, and turned clockwise by the angle of the particle. */
    protected final Quaternionf facing(Camera camera, float partialTick) {
        return new Quaternionf(camera.rotation()).rotateZ(-Mth.lerp(partialTick, this.angleO, this.angle));
    }

    protected static int color(float r, float g, float b, float a) {
        return ARGB.colorFromFloat(Mth.clamp(a, 0.0F, 1.0F), Mth.clamp(r, 0.0F, 1.0F), Mth.clamp(g, 0.0F, 1.0F), Mth.clamp(b, 0.0F, 1.0F));
    }

    protected static void square(FXRenderState state, SingleQuadParticle.Layer layer, Vector3f at, Quaternionf rotation, float half,
            float u0, float v0, float u1, float v1, int color, int light) {
        state.vertex(layer, new Vector3f(half, -half, 0.0F).rotate(rotation).add(at), u1, v1, color, light);
        state.vertex(layer, new Vector3f(half, half, 0.0F).rotate(rotation).add(at), u1, v0, color, light);
        state.vertex(layer, new Vector3f(-half, half, 0.0F).rotate(rotation).add(at), u0, v0, color, light);
        state.vertex(layer, new Vector3f(-half, -half, 0.0F).rotate(rotation).add(at), u0, v1, color, light);
    }

    /** A square with one of the 64 x 64 cells of the sheet. */
    protected final void cell(FXRenderState state, int layer, Camera camera, float partialTick, float half, int cell, int color) {
        float u = cell % 64 / 64.0F;
        float v = cell / 64 / 64.0F;
        square(state, ParticleEngine.sheet(layer), this.fromCamera(camera, partialTick), this.facing(camera, partialTick), half,
                u, v, u + 0.015625F, v + 0.015625F, color, LightCoordsUtil.FULL_BRIGHT);
    }
}
