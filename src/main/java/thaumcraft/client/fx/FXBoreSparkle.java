package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FXBoreSparkle: a twinkle that flies to a target. */
public class FXBoreSparkle extends FXParticle {
    private Vec3 target;
    private @Nullable Entity follows;
    /** How much it strays from its way. */
    protected double wobble = 0.01;

    public FXBoreSparkle(ClientLevel level, double x, double y, double z, double tx, double ty, double tz) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.target = new Vec3(tx, ty, tz);
        this.scale = this.random.nextFloat() * 0.5F + 0.5F;
        int base = Math.max(1, (int) (Mth.sqrt((float) this.target.distanceToSqr(x, y, z)) * 10.0F));
        this.lifetime = base / 2 + this.random.nextInt(base);
        this.setParticleSpeed((float) this.random.nextGaussian() * 0.01F, (float) this.random.nextGaussian() * 0.01F, (float) this.random.nextGaussian() * 0.01F);
        this.setColor(0.2F, 0.6F + this.random.nextFloat() * 0.3F, 0.2F);
        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCameraEntity();
        int visible = mc.options.graphicsPreset().get() == GraphicsPreset.FAST ? 32 : 64;
        if (viewer != null && viewer.distanceToSqr(x, y, z) > visible * visible) {
            this.lifetime = 0;
        }
    }

    /** Goes for the eyes of that one, wherever it is. */
    public FXBoreSparkle follow(Entity target) {
        this.follows = target;
        return this;
    }

    @Override
    public void tick() {
        if (this.follows != null) {
            this.target = this.follows.getEyePosition();
        }
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime || BlockPos.containing(this.x, this.y, this.z).equals(BlockPos.containing(this.target))) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.985;
        this.yd *= 0.95;
        this.zd *= 0.985;
        Vec3 way = this.target.subtract(this.x, this.y, this.z);
        double distance = way.length();
        double max = Math.min(0.25, distance / 15.0);
        if (distance < 2.0) {
            this.scale *= 0.9F;
        }
        way = way.scale(max / distance);
        this.xd = Mth.clamp(this.xd + way.x, -max, max) + this.random.nextGaussian() * this.wobble;
        this.yd = Mth.clamp(this.yd + way.y, -max, max) + this.random.nextGaussian() * this.wobble;
        this.zd = Mth.clamp(this.zd + way.z, -max, max) + this.random.nextGaussian() * this.wobble;
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float bob = Mth.sin(this.age / 3.0F) * 0.5F + 1.0F;
        this.cell(state, 0, camera, partialTick, 0.1F * this.scale * bob, 256 + this.age % 4, color(this.red, this.green, this.blue, 1.0F));
    }
}
