package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.ARGB;

/** Port of 1.12.2 FXVent: a puff of steam that slows down, grows and fades. */
public class FXVent extends FXParticle {
    private static final int LAYER = 1;
    /** Size at which it is gone. */
    private final float fullScale;
    protected double rise = 0.0025;
    protected float growth = 1.15F;

    public FXVent(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, int color, float scale) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.setSize(0.02F, 0.02F);
        this.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        this.scale = (this.random.nextFloat() * 0.1F + 0.05F) * scale;
        this.fullScale = scale;
        double length = Math.sqrt(xd * xd + yd * yd + zd * zd);
        this.xd = this.heading(xd / length);
        this.yd = this.heading(yd / length);
        this.zd = this.heading(zd / length);
        Minecraft mc = Minecraft.getInstance();
        int visible = mc.options.cutoutLeaves().get() ? 50 : 25;
        if (mc.getCameraEntity() == null || mc.getCameraEntity().distanceToSqr(x, y, z) > visible * visible) {
            this.remove();
        }
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    private double heading(double direction) {
        return (direction + this.random.nextGaussian() * (this.random.nextBoolean() ? -1 : 1) * 0.0075F * 5.0F) * 0.125F;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.age++;
        if (this.scale >= this.fullScale) {
            this.remove();
        }

        this.yd += this.rise;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.85F;
        this.yd *= 0.85F;
        this.zd *= 0.85F;
        this.scale = Math.min(this.scale * this.growth, this.fullScale);
        if (this.onGround) {
            this.xd *= 0.7F;
            this.zd *= 0.7F;
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float size = this.scale / this.fullScale;
        this.cell(state, LAYER, camera, partialTick, 0.3F * this.scale, (int) (1.0F + size * 4.0F),
                color(this.red, this.green, this.blue, this.alpha * (1.0F - size)));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(LAYER);
    }
}
