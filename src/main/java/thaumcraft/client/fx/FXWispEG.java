package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.entity.Entity;

/** Port of 1.12.2 FXWispEG: the darkness that falls from eldritch robes and drifts along with them. */
public class FXWispEG extends FXParticle {
    private static final int LAYER = 1;
    /** The first of 13 cells. */
    private static final int CELL = 3 * 64;
    private static final double RANGE_SQUARED = 1024.0;
    private final Entity target;

    public FXWispEG(ClientLevel level, double x, double y, double z, Entity target) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.target = target;
        this.xd = this.random.nextGaussian() * 0.03;
        this.yd = -0.05;
        this.zd = this.random.nextGaussian() * 0.03;
        this.scale = (this.random.nextFloat() * 0.5F + 0.5F) * 2.0F * 0.4F;
        this.lifetime = (int) (40.0 / (this.random.nextFloat() * 0.3 + 0.7));
        this.setSize(0.01F, 0.01F);
        this.setColor(this.random.nextFloat() * 0.05F, this.random.nextFloat() * 0.05F, this.random.nextFloat() * 0.05F);
    }

    /** sic: the next move starts again from where it was without the target. */
    @Override
    public void tick() {
        super.tick();
        if (!this.onGround) {
            this.x += this.target.getDeltaMovement().x;
            this.z += this.target.getDeltaMovement().z;
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        double distance = viewer == null ? 0.0 : Math.min(RANGE_SQUARED, viewer.distanceToSqr(this.x, this.y, this.z));
        float near = (float) (1.0 - distance / RANGE_SQUARED);
        float young = 1.0F - (float) this.age / this.lifetime;
        this.cell(state, LAYER, camera, partialTick, 0.5F * this.scale, CELL + this.age % 13, color(this.red, this.green, this.blue, 0.2F * young * near));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(LAYER);
    }
}
