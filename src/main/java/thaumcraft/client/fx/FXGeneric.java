package thaumcraft.client.fx;

import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Quaternionf;

/** Port of 1.12.2 FXGeneric: a cell of the particle sheet, or several one after another, with all that can be set about it. */
public class FXGeneric extends FXParticle {
    private boolean doneFrames;
    private boolean flipped;
    private double windX;
    private double windZ;
    private int layer;
    private float redEnd;
    private float greenEnd;
    private float blueEnd;
    private boolean loop;
    private float rotationSpeed;
    private int startParticle;
    private int numParticles = 1;
    private int particleInc = 1;
    private float[] scaleKeys = {1.0F};
    private float[] scaleFrames = {0.0F};
    private float[] alphaKeys = {1.0F};
    private float[] alphaFrames = {0.0F};
    private double slowDown = 0.98F;
    private float randomX;
    private float randomY;
    private float randomZ;
    private int[] finalFrames = {};
    private boolean angled;
    private float angleYaw;
    private float anglePitch;
    /** Cells in a row of the sheet; index is one of them. */
    protected int gridSize = 64;
    protected int index;

    public FXGeneric(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd);
        this.setSize(0.1F, 0.1F);
        this.setPos(x, y, z);
    }

    /** The keys spread evenly over the life. */
    private float[] frames(float[] keys) {
        float[] frames = new float[this.lifetime + 1];
        float inc = (float) (keys.length - 1) / this.lifetime;
        float at = 0.0F;
        for (int i = 0; i <= this.lifetime; i++) {
            int key = Mth.floor(at);
            float diff = key < keys.length - 1 ? keys[key + 1] - keys[key] : 0.0F;
            frames[i] = keys[key] + diff * (at - key);
            at += inc;
        }
        return frames;
    }

    @Override
    public void tick() {
        if (!this.doneFrames) {
            this.doneFrames = true;
            this.alphaFrames = this.frames(this.alphaKeys);
            this.scaleFrames = this.frames(this.scaleKeys);
        }
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        this.angleO = this.angle;
        this.angle += Mth.PI * this.rotationSpeed * 2.0F;
        this.yd -= 0.04 * this.gravity;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= this.slowDown;
        this.yd *= this.slowDown;
        this.zd *= this.slowDown;
        this.xd += this.random.nextGaussian() * this.randomX;
        this.yd += this.random.nextGaussian() * this.randomY;
        this.zd += this.random.nextGaussian() * this.randomZ;
        this.xd += this.windX;
        this.zd += this.windZ;
        if (this.onGround && this.slowDown != 1.0) {
            this.xd *= 0.7F;
            this.zd *= 0.7F;
        }
    }

    /** Sets the cell, opacity and size of this moment. */
    protected final void updateFrame() {
        if (this.loop) {
            this.index = this.startParticle + this.age / this.particleInc % this.numParticles;
        } else {
            float life = (float) this.age / this.lifetime;
            this.index = (int) (this.startParticle + Math.min(this.numParticles * life, this.numParticles - 1));
        }
        if (this.finalFrames.length > 0 && this.age > this.lifetime - this.finalFrames.length) {
            this.index = this.finalFrames[Math.max(0, this.lifetime - this.age)];
        }
        this.alpha = this.alphaFrames[Math.min(this.age, this.alphaFrames.length - 1)];
        this.scale = this.scaleFrames[Math.min(this.age, this.scaleFrames.length - 1)];
    }

    protected final int colorAt(float partialTick) {
        float life = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        return color(Mth.lerp(life, this.red, this.redEnd), Mth.lerp(life, this.green, this.greenEnd), Mth.lerp(life, this.blue, this.blueEnd), this.alpha);
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        this.updateFrame();
        float cell = 1.0F / this.gridSize;
        float u = this.index % this.gridSize * cell;
        float v = this.index / this.gridSize * cell;
        Quaternionf rotation = this.angled
                // seen from the other side, hence the half turn
                ? Axis.YP.rotationDegrees(-this.angleYaw + 90.0F).rotateX((this.anglePitch + 90.0F) * Mth.DEG_TO_RAD)
                        .rotateZ(Mth.lerp(partialTick, this.angleO, this.angle)).rotateY(Mth.PI)
                : this.facing(camera, partialTick);
        square(state, ParticleEngine.sheet(this.layer), this.fromCamera(camera, partialTick), rotation, 0.1F * this.scale,
                this.flipped ? u + cell : u, v, this.flipped ? u : u + cell, v + cell, this.colorAt(partialTick), LightCoordsUtil.FULL_BRIGHT);
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(this.layer);
    }

    public void setFlipped(boolean flip) {
        this.flipped = flip;
    }

    /** Drifts with the wind, which follows the phase of the moon. */
    public void setWind(double strength) {
        int moon = this.level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, BlockPos.containing(this.x, this.y, this.z)).index();
        float angle = moon * (40 + this.random.nextInt(10)) / 180.0F * Mth.PI;
        this.windX = 0.1 * Mth.cos(angle) * strength;
        this.windZ = -0.1 * Mth.sin(angle) * strength;
    }

    public void setLayer(int layer) {
        this.layer = layer;
    }

    @Override
    public void setColor(float r, float g, float b) {
        this.setColor(r, g, b, r, g, b);
    }

    public void setColor(float r, float g, float b, float r2, float g2, float b2) {
        super.setColor(r, g, b);
        this.redEnd = r2;
        this.greenEnd = g2;
        this.blueEnd = b2;
    }

    public void setLoop(boolean loop) {
        this.loop = loop;
    }

    public void setRotationSpeed(float speed) {
        this.rotationSpeed = speed * Mth.DEG_TO_RAD;
    }

    public void setRotationSpeed(float start, float speed) {
        this.angle = start * Mth.TWO_PI;
        this.setRotationSpeed(speed);
    }

    public void setMaxAge(int max) {
        this.lifetime = max;
    }

    public void setParticles(int start, int num, int inc) {
        this.startParticle = start;
        this.numParticles = num;
        this.particleInc = inc;
    }

    public void setParticle(int start) {
        this.setParticles(start, 1, 1);
    }

    public void setScale(float... scale) {
        this.scaleKeys = scale;
    }

    public void setAlpha(float... alpha) {
        this.alphaKeys = alpha;
    }

    public void setSlowDown(double slowDown) {
        this.slowDown = slowDown;
    }

    public void setRandomMovementScale(float x, float y, float z) {
        this.randomX = x;
        this.randomY = y;
        this.randomZ = z;
    }

    public void setFinalFrames(int... frames) {
        this.finalFrames = frames;
    }

    /** Lies still at these angles in place of facing the camera. */
    public void setAngles(float yaw, float pitch) {
        this.angleYaw = yaw;
        this.anglePitch = pitch;
        this.angled = true;
    }

    public void setGravity(float gravity) {
        this.gravity = gravity;
    }

    public void setGridSize(int gridSize) {
        this.gridSize = gridSize;
    }

    /** The name is of 1.12: false is what lets it through blocks. */
    public void setNoClip(boolean clip) {
        this.hasPhysics = clip;
    }
}
