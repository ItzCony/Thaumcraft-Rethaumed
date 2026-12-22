package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 FXSwarm: an insect that circles around its swarm, scatters when that is hurt, and drops when it is dead. */
public class FXSwarm extends FXParticle {
    private static final int LAYER = 1;
    /** When the buzzing that is heard ends; of all swarms, at most three. */
    private static final List<Long> BUZZ = new ArrayList<>();
    private final Entity target;
    private final float speed;
    private final float turnSpeed;
    private final float weight;
    private float yaw;
    private float pitch;
    private int dead;

    public FXSwarm(ClientLevel level, double x, double y, double z, Entity target, float r, float g, float b, float speed, float turnSpeed, float weight) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.setColor(r, g, b);
        this.scale = this.random.nextFloat() * 0.5F + 1.0F;
        this.target = target;
        this.speed = speed;
        this.turnSpeed = turnSpeed;
        this.weight = weight;
        this.setParticleSpeed((this.random.nextFloat() - this.random.nextFloat()) * 0.2F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F,
                (this.random.nextFloat() - this.random.nextFloat()) * 0.2F);
    }

    private boolean isTargetAlive() {
        return !this.target.isRemoved() && !(this.target instanceof LivingEntity living && living.deathTime > 0);
    }

    private boolean isTargetHurt() {
        return this.target instanceof LivingEntity living && living.hurtTime > 0;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.age++;
        boolean alive = this.isTargetAlive();
        if (alive) {
            this.yd += this.weight;
        } else {
            this.dead++;
            this.xd *= 0.9;
            this.zd *= 0.9;
            this.yd -= this.weight / 2.0F;
            if (this.dead > 50) {
                this.remove();
            }
        }
        this.move(this.xd, this.yd, this.zd);
        this.xd *= 0.985;
        this.yd *= 0.985;
        this.zd *= 0.985;
        if (alive) {
            boolean toward = this.target.distanceToSqr(this.x, this.y, this.z) > this.target.getBbWidth() && !this.isTargetHurt();
            float turn = this.turnSpeed / 2.0F + this.random.nextInt((int) (this.turnSpeed / 2.0F));
            float turn2 = this.turnSpeed / 2.0F + this.random.nextInt((int) (this.turnSpeed / 2.0F));
            this.face(toward ? turn : -turn, toward ? turn2 : -turn2);
            this.head(Vec3.directionFromRotation(this.pitch, this.yaw), this.speed, 15.0F);
        }
        if (BUZZ.size() < 3 && this.random.nextInt(50) == 0 && this.level.getNearestPlayer(this.x, this.y, this.z, 8.0, false) != null) {
            this.level.playLocalSound(this.x, this.y, this.z, ModSounds.FLY.get(), SoundSource.HOSTILE, 0.03F, 0.5F + this.random.nextFloat() * 0.4F, false);
            BUZZ.add(System.nanoTime() + 1_500_000L);
        }
        if (BUZZ.size() >= 3 && BUZZ.getFirst() < System.nanoTime()) {
            BUZZ.removeFirst();
        }
    }

    private void face(float maxYaw, float maxPitch) {
        double dx = this.target.getX() - this.x;
        double dz = this.target.getZ() - this.z;
        double dy = this.target.getBoundingBox().getCenter().y - this.getBoundingBox().getCenter().y;
        this.pitch = turn(this.pitch, (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG), maxPitch);
        this.yaw = turn(this.yaw, (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F, maxYaw);
    }

    /** sic: with a negative limit it turns away, by no more than that. */
    private static float turn(float from, float to, float max) {
        float by = Mth.wrapDegrees(to - from);
        if (by > max) {
            by = max;
        }
        if (by < -max) {
            by = -max;
        }
        return from + by;
    }

    private void head(Vec3 way, double speed, double spread) {
        Vec3 motion = way.normalize().add(this.random.nextGaussian() * 0.0075F * spread, this.random.nextGaussian() * 0.0075F * spread,
                this.random.nextGaussian() * 0.0075F * spread).scale(speed);
        this.setParticleSpeed(motion.x, motion.y, motion.z);
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float bob = Mth.sin(this.age / 3.0F) * 0.25F + 1.0F;
        float shade = this.isTargetHurt() ? 2.0F : 1.0F;
        this.cell(state, LAYER, camera, partialTick, 0.1F * this.scale * bob, 4 * 64 + 7 + this.age % 8,
                color(this.red, this.green / shade, this.blue / shade, (50.0F - this.dead) / 50.0F));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.group(LAYER);
    }
}
