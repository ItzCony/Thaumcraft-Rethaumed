package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Port of 1.12.2 FXSmokeSpiral: a puff that winds down around the middle of a sphere, but never through the floor. */
public class FXSmokeSpiral extends FXParticle {
    private static final float CELL = 1.0F / 64.0F;

    private final float radius;
    private final int start;
    private final int floor;

    public FXSmokeSpiral(ClientLevel level, double x, double y, double z, float radius, int start, int floor) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.lifetime = 20 + this.random.nextInt(10);
        this.scale = this.random.nextFloat() + 1.0F;
        this.radius = radius;
        this.start = start;
        this.floor = floor;
    }

    @Override
    public void tick() {
        this.alpha = (float) (this.lifetime - this.age) / this.lifetime;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float life = (this.age + partialTick) / this.lifetime;
        float around = (this.start + 720.0F * life) * Mth.DEG_TO_RAD;
        float down = (90.0F - 180.0F * life) * Mth.DEG_TO_RAD;
        Vector3f at = this.fromCamera(camera, partialTick).add(
                -Mth.sin(around) * Mth.cos(down) * this.radius,
                (float) (Math.max(this.y - Mth.sin(down) * this.radius, this.floor + 0.1F) - this.y),
                Mth.cos(around) * Mth.cos(down) * this.radius);
        float u = (int) (1.0F + (float) this.age / this.lifetime * 4.0F) * CELL;
        square(state, ParticleEngine.lit(ParticleEngine.TEXTURE), at, this.facing(camera, partialTick), 0.15F * this.scale, u, 0.0F, u + CELL, CELL,
                color(this.red, this.green, this.blue, 0.66F * this.alpha), this.getLightCoords(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.litGroup();
    }
}
