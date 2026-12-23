package thaumcraft.client.fx;

import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

/** Port of 1.12.2 FXSonic: ripples in front of whoever screams. */
public class FXSonic extends FXHemisphere {
    private static final List<SingleQuadParticle.Layer> FRAMES = frames("ripple", ParticleEngine::lit);
    private final Entity target;
    private final float yaw;
    private final float pitch;

    public FXSonic(ClientLevel level, Entity target, int age) {
        super(level, target.getX(), target.getEyeY(), target.getZ());
        this.target = target;
        this.yaw = target.getYHeadRot();
        this.pitch = target.getXRot();
        this.lifetime = age + this.random.nextInt(age / 2);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        this.setPos(this.target.getX(), this.target.getEyeY(), this.target.getZ());
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float fade = (this.age + partialTick) / this.lifetime;
        float height = this.target.getBbHeight();
        Matrix4f pose = new Matrix4f().translation(this.fromCamera(camera, partialTick)).rotate(Axis.YP.rotationDegrees(-this.yaw)).rotate(Axis.XP.rotationDegrees(this.pitch))
                .translate(0.0F, 0.0F, 2.0F * height + this.target.getBbWidth() / 2.0F).scale(0.25F * height, 0.25F * height, -height);
        draw(state, FRAMES.get(Math.min(14, (int) (14.0F * fade))), pose, color(0.5F, 0.5F, 0.5F, 1.0F));
    }
}
