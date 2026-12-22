package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Port of 1.12.2 FXVisSparkle: a spark that grows, then flies to a target and fades into it. */
public class FXVisSparkle extends FXParticle {
    private final Vec3 target;
    private final float sizeMod;

    public FXVisSparkle(ClientLevel level, double x, double y, double z, double tx, double ty, double tz) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.target = new Vec3(tx, ty, tz);
        this.scale = 0.0F;
        this.lifetime = 1000;
        this.setParticleSpeed((float) this.random.nextGaussian() * 0.01F, (float) this.random.nextGaussian() * 0.01F, (float) this.random.nextGaussian() * 0.01F);
        this.sizeMod = 45 + this.random.nextInt(15);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.move(this.xd, this.yd, this.zd);
        Vec3 way = this.target.subtract(this.x, this.y, this.z);
        double distance = way.length();
        if (distance < 2.0) {
            this.scale *= 0.95F;
        }
        if (distance < 0.2) {
            this.lifetime = this.age;
        }
        if (this.age < 10) {
            this.scale = this.age / this.sizeMod;
        }
        way = way.scale(0.1F / distance);
        this.xd = Mth.clamp((float) (this.xd * 0.985 + way.x), -0.1F, 0.1F);
        this.yd = Mth.clamp((float) (this.yd * 0.985 + way.y), -0.1F, 0.1F);
        this.zd = Mth.clamp((float) (this.zd * 0.985 + way.z), -0.1F, 0.1F);
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float bob = Mth.sin(this.age / 3.0F) * 0.3F + 6.0F;
        this.cell(state, 0, camera, partialTick, 0.1F * this.scale * bob, 512 + this.age % 16, color(this.red, this.green, this.blue, 0.5F));
    }
}
