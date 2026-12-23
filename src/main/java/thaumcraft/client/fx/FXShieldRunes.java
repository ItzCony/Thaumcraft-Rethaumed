package thaumcraft.client.fx;

import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FXShieldRunes: a dome of runes over a pedestal. or around an entity. TODO(champions): the ripples around them. */
public class FXShieldRunes extends FXHemisphere {
    private static final List<SingleQuadParticle.Layer> FRAMES = frames("hemis", ParticleEngine::litAdditive);
    private static final float SIZE = 0.4F;

    private final Quaternionf rotation;
    /** What it stays around, null over a pedestal. */
    private final @Nullable Entity target;

    public FXShieldRunes(ClientLevel level, double x, double y, double z, @Nullable Entity target, int age, float yaw, float pitch) {
        super(level, x, y, z);
        this.target = target;
        if (target == null) {
            this.setColor(0.65F, 0.1F, 0.5F);
        } else {
            this.follow();
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
        }
        this.lifetime = age + this.random.nextInt(age / 2);
        this.rotation = Axis.YP.rotationDegrees(180.0F - yaw).mul(Axis.XP.rotationDegrees(-pitch));
    }

    private void follow() {
        this.setPos(this.target.getX(), this.target.getY(0.5), this.target.getZ());
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        if (this.target != null) {
            this.follow();
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float fade = (this.age + partialTick) / this.lifetime;
        SingleQuadParticle.Layer layer = FRAMES.get(Math.min(14, (int) (14.0F * fade)));
        int color = color(this.red, this.green, this.blue, Math.min(1.0F, (1.0F - fade) * 3.0F));
        float size = this.target == null ? SIZE : 0.2F * this.target.getBbHeight();
        draw(state, layer, new Matrix4f().translation(this.fromCamera(camera, partialTick)).rotate(this.rotation).scale(size), color);
    }
}
