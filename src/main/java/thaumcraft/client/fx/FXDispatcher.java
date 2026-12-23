package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 FXDispatcher: every visual effect of the mod by name, with the numbers of 1.12. Client only, so common code
 * may call it only where the level is known to be a client one. Effects of content that is not ported yet are still missing.
 */
public class FXDispatcher {
    public static final FXDispatcher INSTANCE = new FXDispatcher();

    private final RandomSource rand = RandomSource.create();

    private ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    /** 1.12 getBoundingBox: a full block where there is no shape. */
    private AABB bounds(BlockPos pos) {
        VoxelShape shape = this.level().getBlockState(pos).getShape(this.level(), pos);
        return shape.isEmpty() ? new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0) : shape.bounds();
    }

    /** One in two is a third of the size. */
    public void drawFireMote(float x, float y, float z, float vx, float vy, float vz, int color, float alpha, float scale) {
        boolean small = this.level().getRandom().nextBoolean();
        FXFireMote glow = new FXFireMote(this.level(), x, y, z, vx, vy, vz, ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color),
                small ? scale / 3.0F : scale, small ? 1 : 0);
        glow.setAlpha(alpha);
        ParticleEngine.addEffect(glow);
    }

    /** 1.12 GenPart: a particle as numbers, which common code may have without the classes of the client. */
    public static class GenPart {
        public int grid = 64;
        public int age;
        public float redStart = 1.0F;
        public float greenStart = 1.0F;
        public float blueStart = 1.0F;
        public float[] alpha = {1.0F};
        public float[] scale = {1.0F};
        public float rot;
        public float rotstart;
        public boolean loop;
        public int partStart;
        public int partNum = 1;
        public int layer;
        public double slowDown = 0.98F;
        public float grav;
        public int delay;
        /** How far it strays at random each tick. */
        public float[] wander = {0.0F, 0.0F, 0.0F};
    }

    public void drawGenericParticles(double x, double y, double z, double mx, double my, double mz, GenPart part) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, mx, my, mz);
        fb.setMaxAge(part.age);
        fb.setColor(part.redStart, part.greenStart, part.blueStart);
        fb.setAlpha(part.alpha);
        fb.setLoop(part.loop);
        fb.setParticles(part.partStart, part.partNum, 1);
        fb.setScale(part.scale);
        fb.setLayer(part.layer);
        fb.setRotationSpeed(part.rotstart, part.rot);
        fb.setSlowDown(part.slowDown);
        fb.setGravity(part.grav);
        fb.setGridSize(part.grid);
        fb.setRandomMovementScale(part.wander[0], part.wander[1], part.wander[2]);
        ParticleEngine.addEffectWithDelay(fb, part.delay);
    }

    public void drawAlumentum(float x, float y, float z, float vx, float vy, float vz, float r, float g, float b, float alpha,
            float scale) {
        FXFireMote glow = new FXFireMote(this.level(), x, y, z, vx, vy, vz, r, g, b, scale, 1);
        glow.setAlpha(alpha);
        ParticleEngine.addEffect(glow);
    }

    public void drawGenericParticles(double x, double y, double z, double x2, double y2, double z2, float r, float g, float b, float alpha,
            boolean loop, int start, int num, int inc, int age, int delay, float scale, float rot, int layer) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(age);
        fb.setColor(r, g, b);
        fb.setAlpha(alpha);
        fb.setLoop(loop);
        fb.setParticles(start, num, inc);
        fb.setScale(scale);
        fb.setLayer(layer);
        fb.setRotationSpeed(rot);
        ParticleEngine.addEffectWithDelay(fb, delay);
    }

    public void drawLevitatorParticles(double x, double y, double z, double x2, double y2, double z2) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(200 + this.rand.nextInt(100));
        fb.setColor(0.5F, 0.5F, 0.2F);
        fb.setAlpha(0.3F, 0.0F);
        fb.setGridSize(16);
        fb.setParticles(56, 1, 1);
        fb.setScale(2.0F, 5.0F);
        fb.setLayer(0);
        fb.setSlowDown(1.0);
        fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
        ParticleEngine.addEffect(fb);
    }

    /** Mist rises from the shape of a block. */
    public void drawBlockMistParticles(BlockPos p, int color) {
        VoxelShape shape = this.level().getBlockState(p).getShape(this.level(), p);
        AABB box = shape.isEmpty() ? new AABB(BlockPos.ZERO) : shape.bounds();
        for (int a = 0; a < 8; a++) {
            FXGeneric fb = new FXGeneric(this.level(), p.getX() + box.minX + this.rand.nextFloat() * box.getXsize(),
                    p.getY() + box.minY + this.rand.nextFloat() * box.getYsize(), p.getZ() + box.minZ + this.rand.nextFloat() * box.getZsize(),
                    this.rand.nextGaussian() * 0.01, this.rand.nextFloat() * 0.075, this.rand.nextGaussian() * 0.01);
            fb.setMaxAge(50 + this.rand.nextInt(25));
            fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
            fb.setAlpha(0.0F, 0.5F, 0.4F, 0.3F, 0.2F, 0.1F, 0.0F);
            fb.setGridSize(16);
            fb.setParticles(56, 1, 1);
            fb.setScale(5.0F, 1.0F);
            fb.setLayer(0);
            fb.setSlowDown(1.0);
            fb.setGravity(0.1F);
            fb.setWind(0.001);
            fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
            ParticleEngine.addEffect(fb);
        }
    }

    /** A thread of stars. */
    public void voidStreak(double x, double y, double z, double x2, double y2, double z2, int seed, float scale) {
        ParticleEngine.addEffect(new FXVoidStream(this.level(), x, y, z, x2, y2, z2, seed, scale));
    }

    /** A spark of vis flies from one block into another. */
    public void sparkle(float x, float y, float z, float r, float g, float b) {
        if (this.rand.nextInt(6) < 4) {
            this.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, r, g, b, 0.9F, true, 320, 16, 1, 6 + this.rand.nextInt(4), 0,
                    0.6F + this.rand.nextFloat() * 0.2F, 0.0F, 0);
        }
    }

    public void drawFocusCloudParticle(double x, double y, double z, double mx, double my, double mz, int color) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, mx, my, mz);
        fb.setMaxAge(20 + this.rand.nextInt(10));
        fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        fb.setAlpha(0.0F, 0.66F, 0.0F);
        fb.setGridSize(16);
        fb.setParticles(56 + this.rand.nextInt(4), 1, 1);
        fb.setScale(5.0F + this.rand.nextFloat(), 10.0F + this.rand.nextFloat());
        fb.setLayer(0);
        fb.setSlowDown(0.99);
        fb.setWind(0.001);
        fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -0.25F : 0.25F);
        ParticleEngine.addEffect(fb);
    }

    public void drawGolemFlyParticles(double x, double y, double z, double x2, double y2, double z2) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(20 + this.rand.nextInt(5));
        fb.setAlpha(0.3F, 0.0F);
        fb.setGridSize(16);
        fb.setParticles(56, 1, 1);
        fb.setScale(1.5F, 3.0F, 8.0F);
        fb.setLayer(0);
        fb.setSlowDown(1.0);
        fb.setWind(0.001);
        fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
        ParticleEngine.addEffect(fb);
    }

    public void visSparkle(int x, int y, int z, int x2, int y2, int z2, int color) {
        FXVisSparkle fb = new FXVisSparkle(this.level(), x + this.rand.nextFloat(), y + this.rand.nextFloat(), z + this.rand.nextFloat(),
                x2 + 0.4 + this.rand.nextFloat() * 0.2F, y2 + 0.4 + this.rand.nextFloat() * 0.2F, z2 + 0.4 + this.rand.nextFloat() * 0.2F);
        fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        ParticleEngine.addEffect(fb);
    }

    public void drawPollutionParticles(BlockPos p) {
        float x = p.getX() + 0.2F + this.rand.nextFloat() * 0.6F;
        float y = p.getY() + 0.2F + this.rand.nextFloat() * 0.6F;
        float z = p.getZ() + 0.2F + this.rand.nextFloat() * 0.6F;
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, (this.rand.nextFloat() - this.rand.nextFloat()) * 0.005, 0.02,
                (this.rand.nextFloat() - this.rand.nextFloat()) * 0.005);
        fb.setMaxAge(100 + this.rand.nextInt(60));
        fb.setColor(1.0F, 0.3F, 0.9F);
        fb.setAlpha(0.5F, 0.0F);
        fb.setGridSize(16);
        fb.setParticles(56, 1, 1);
        fb.setScale(2.0F, 5.0F);
        fb.setLayer(1);
        fb.setSlowDown(1.0);
        fb.setWind(0.001);
        fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
        ParticleEngine.addEffect(fb);
    }

    public void drawBlockSparkles(BlockPos p, Vec3 start) {
        AABB bs = this.bounds(p);
        int num = (int)(bs.getSize() * 20.0);
        for (Direction face : Direction.values()) {
            BlockState state = this.level().getBlockState(p.relative(face));
            if (!state.isSolidRender() && !state.isFaceSturdy(this.level(), p.relative(face), face.getOpposite())) {
                boolean rx = face.getStepX() == 0;
                boolean ry = face.getStepY() == 0;
                boolean rz = face.getStepZ() == 0;
                double mx = 0.5 + face.getStepX() * 0.51;
                double my = 0.5 + face.getStepY() * 0.51;
                double mz = 0.5 + face.getStepZ() * 0.51;
                for (int a = 0; a < num * 2; a++) {
                    double x = mx;
                    double y = my;
                    double z = mz;
                    if (rx) {
                        x += this.rand.nextGaussian() * 0.6;
                    }
                    if (ry) {
                        y += this.rand.nextGaussian() * 0.6;
                    }
                    if (rz) {
                        z += this.rand.nextGaussian() * 0.6;
                    }
                    x = Mth.clamp(x, bs.minX, bs.maxX);
                    y = Mth.clamp(y, bs.minY, bs.maxY);
                    z = Mth.clamp(z, bs.minZ, bs.maxZ);
                    float r = Mth.nextInt(this.rand, 255, 255) / 255.0F;
                    float g = Mth.nextInt(this.rand, 189, 255) / 255.0F;
                    float b = Mth.nextInt(this.rand, 64, 255) / 255.0F;
                    Vec3 v1 = new Vec3(p.getX() + x, p.getY() + y, p.getZ() + z);
                    double delay = this.rand.nextInt(5) + v1.distanceTo(start) * 16.0;
                    this.drawSimpleSparkle(this.rand, p.getX() + x, p.getY() + y, p.getZ() + z, 0.0, 0.0025, 0.0,
                            0.4F + (float)this.rand.nextGaussian() * 0.1F, r, g, b, (int)delay, 1.0F, 0.01F, 16);
                }
            }
        }
    }

    public void drawSimpleSparkle(RandomSource rand, double x, double y, double z, double x2, double y2, double z2, float scale, float r,
            float g, float b, int delay, float decay, float grav, int baseAge) {
        boolean sp = rand.nextFloat() < 0.2;
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        int age = baseAge * 4 + this.rand.nextInt(baseAge);
        fb.setMaxAge(age);
        fb.setColor(r, g, b);
        float[] alphas = new float[6 + rand.nextInt(age / 3)];
        for (int a = 1; a < alphas.length - 1; a++) {
            alphas[a] = rand.nextFloat();
        }
        fb.setAlpha(alphas);
        fb.setParticles(sp ? 320 : 512, 16, 1);
        fb.setLoop(true);
        fb.setGravity(grav);
        fb.setScale(scale, scale * 2.0F);
        fb.setLayer(0);
        fb.setSlowDown(decay);
        fb.setRandomMovementScale(5.0E-4F, 0.001F, 5.0E-4F);
        fb.setWind(5.0E-4);
        ParticleEngine.addEffectWithDelay(fb, delay);
    }

    public void drawSimpleSparkleGui(RandomSource rand, double x, double y, double x2, double y2, float scale, float r, float g, float b,
            int delay, float decay, float grav) {
        boolean sp = rand.nextFloat() < 0.2;
        FXGenericGui fb = new FXGenericGui(this.level(), x, y, 0.0, x2, y2, 0.0);
        fb.setMaxAge(32 + this.rand.nextInt(8));
        fb.setColor(r, g, b);
        fb.setAlpha(0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
        fb.setParticles(sp ? 320 : 512, 16, 1);
        fb.setLoop(true);
        fb.setGravity(grav);
        fb.setScale(scale, scale * 2.0F);
        fb.setNoClip(false);
        fb.setLayer(4);
        fb.setSlowDown(decay);
        fb.setRandomMovementScale(0.025F, 0.025F, 0.0F);
        ParticleEngine.addEffectWithDelay(fb, delay);
    }

    public void drawWispyMotesOnBlock(BlockPos pos, int age, float grav) {
        this.drawWispyMotes(pos.getX() + this.rand.nextFloat(), pos.getY(), pos.getZ() + this.rand.nextFloat(), 0.0, 0.0, 0.0, age,
                0.4F + this.rand.nextFloat() * 0.6F, 0.6F + this.rand.nextFloat() * 0.4F, 0.6F + this.rand.nextFloat() * 0.4F, grav);
    }

    public void drawWispyMotes(double d, double e, double f, double vx, double vy, double vz, int age, float grav) {
        this.drawWispyMotes(d, e, f, vx, vy, vz, age, 0.25F + this.rand.nextFloat() * 0.75F, 0.25F + this.rand.nextFloat() * 0.75F,
                0.25F + this.rand.nextFloat() * 0.75F, grav);
    }

    public void drawWispyMotes(double d, double e, double f, double vx, double vy, double vz, int age, float r, float g, float b,
            float grav) {
        FXGeneric fb = new FXGeneric(this.level(), d, e, f, vx, vy, vz);
        fb.setMaxAge((int)(age + age / 2 * this.rand.nextFloat()));
        fb.setColor(r, g, b);
        fb.setAlpha(0.0F, 0.6F, 0.6F, 0.0F);
        fb.setGridSize(64);
        fb.setParticles(512, 16, 1);
        fb.setScale(1.0F, 0.5F);
        fb.setLoop(true);
        fb.setWind(0.001);
        fb.setGravity(grav);
        fb.setRandomMovementScale(0.0025F, 0.0F, 0.0025F);
        ParticleEngine.addEffect(fb);
    }

    /** A letter that sinks to the open book of a research table (1.12 BlockResearchTable.randomDisplayTick). */
    public void researchTableRune(BlockPos pos, RandomSource rand) {
        double xx = rand.nextGaussian() / 2.0;
        double zz = rand.nextGaussian() / 2.0;
        double yy = 1.5 + rand.nextFloat();
        int a = 40 + rand.nextInt(20);
        FXGeneric fb = new FXGeneric(this.level(), pos.getX() + 0.5 + xx, pos.getY() + yy, pos.getZ() + 0.5 + zz,
                -xx / a, -(yy - 0.85) / a, -zz / a);
        fb.setMaxAge(a);
        fb.setColor(0.5F + rand.nextFloat() * 0.5F, 0.5F + rand.nextFloat() * 0.5F, 0.5F + rand.nextFloat() * 0.5F);
        fb.setAlpha(0.0F, 0.25F, 0.5F, 0.75F, 0.0F);
        fb.setParticles(384 + rand.nextInt(16), 1, 1);
        fb.setScale(0.8F + rand.nextFloat() * 0.3F, 0.3F);
        fb.setLayer(0);
        ParticleEngine.addEffect(fb);
    }

    public void crucibleBubble(float x, float y, float z, float cr, float cg, float cb) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(15 + this.rand.nextInt(10));
        fb.setScale(this.rand.nextFloat() * 0.3F + 0.3F);
        fb.setColor(cr, cg, cb);
        fb.setRandomMovementScale(0.002F, 0.002F, 0.002F);
        fb.setGravity(-0.001F);
        fb.setParticle(64);
        fb.setFinalFrames(65, 66, 66);
        ParticleEngine.addEffect(fb);
    }

    public void crucibleBoil(BlockPos pos, TileCrucible tile, int j) {
        for (int a = 0; a < 2; a++) {
            FXGeneric fb = new FXGeneric(this.level(), pos.getX() + 0.2F + this.rand.nextFloat() * 0.6F,
                    pos.getY() + 0.1F + tile.getFluidHeight(), pos.getZ() + 0.2F + this.rand.nextFloat() * 0.6F, 0.0, 0.002, 0.0);
            fb.setMaxAge((int)(7.0 + 8.0 / (Math.random() * 0.8 + 0.2)));
            fb.setScale(this.rand.nextFloat() * 0.3F + 0.2F);
            if (tile.aspects.size() == 0) {
                fb.setColor(1.0F, 1.0F, 1.0F);
            } else {
                int color = tile.aspects.getAspects()[this.rand.nextInt(tile.aspects.getAspects().length)].getColor();
                fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
            }
            fb.setRandomMovementScale(0.001F, 0.001F, 0.001F);
            fb.setGravity(-0.025F * j);
            fb.setParticle(64);
            fb.setFinalFrames(65, 66);
            ParticleEngine.addEffect(fb);
        }
    }

    public void crucibleFroth(float x, float y, float z) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(4 + this.rand.nextInt(3));
        fb.setScale(this.rand.nextFloat() * 0.2F + 0.2F);
        fb.setColor(0.5F, 0.5F, 0.7F);
        fb.setRandomMovementScale(0.001F, 0.001F, 0.001F);
        fb.setGravity(0.1F);
        fb.setParticle(64);
        fb.setFinalFrames(65, 66);
        ParticleEngine.addEffect(fb);
    }

    public void crucibleFrothDown(float x, float y, float z) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(12 + this.rand.nextInt(12));
        fb.setScale(this.rand.nextFloat() * 0.2F + 0.4F);
        fb.setColor(0.25F, 0.0F, 0.75F);
        fb.setAlpha(0.8F);
        fb.setRandomMovementScale(0.001F, 0.001F, 0.001F);
        fb.setGravity(0.05F);
        fb.setNoClip(false);
        fb.setParticle(73);
        fb.setFinalFrames(65, 66);
        fb.setLayer(1);
        ParticleEngine.addEffect(fb);
    }

    public void drawBamf(BlockPos p, boolean sound, boolean flair, Direction side) {
        this.drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, flair, side);
    }

    public void drawBamf(BlockPos p, float r, float g, float b, boolean sound, boolean flair, Direction side) {
        this.drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, r, g, b, sound, flair, side);
    }

    public void drawBamf(BlockPos p, int color, boolean sound, boolean flair, Direction side) {
        this.drawBamf(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, color, sound, flair, side);
    }

    public void drawBamf(double x, double y, double z, int color, boolean sound, boolean flair, Direction side) {
        float r = ARGB.redFloat(color);
        float g = ARGB.greenFloat(color);
        float b = ARGB.blueFloat(color);
        this.drawBamf(x, y, z, r, g, b, sound, flair, side);
    }

    public void drawBamf(double x, double y, double z, boolean sound, boolean flair, Direction side) {
        this.drawBamf(x, y, z, 0.5F, 0.1F, 0.6F, sound, flair, side);
    }

    public void drawBamf(double x, double y, double z, float r, float g, float b, boolean sound, boolean flair, Direction side) {
        if (sound) {
            this.level().playLocalSound(x, y, z, ModSounds.POOF.get(), SoundSource.BLOCKS, 0.4F,
                    1.0F + (float)this.rand.nextGaussian() * 0.05F, false);
        }
        for (int a = 0; a < 6 + this.rand.nextInt(3) + 2; a++) {
            double vx = (0.05F + this.rand.nextFloat() * 0.05F) * (this.rand.nextBoolean() ? -1 : 1);
            double vy = (0.05F + this.rand.nextFloat() * 0.05F) * (this.rand.nextBoolean() ? -1 : 1);
            double vz = (0.05F + this.rand.nextFloat() * 0.05F) * (this.rand.nextBoolean() ? -1 : 1);
            if (side != null) {
                vx += side.getStepX() * 0.1F;
                vy += side.getStepY() * 0.1F;
                vz += side.getStepZ() * 0.1F;
            }
            FXGeneric fb2 = new FXGeneric(this.level(), x + vx * 2.0, y + vy * 2.0, z + vz * 2.0, vx / 2.0, vy / 2.0, vz / 2.0);
            fb2.setMaxAge(20 + this.rand.nextInt(15));
            fb2.setColor(Mth.clamp(r * (1.0F + (float)this.rand.nextGaussian() * 0.1F), 0.0F, 1.0F),
                    Mth.clamp(g * (1.0F + (float)this.rand.nextGaussian() * 0.1F), 0.0F, 1.0F),
                    Mth.clamp(b * (1.0F + (float)this.rand.nextGaussian() * 0.1F), 0.0F, 1.0F));
            fb2.setAlpha(1.0F, 0.1F);
            fb2.setGridSize(16);
            fb2.setParticles(123, 5, 1);
            fb2.setScale(3.0F, 4.0F + this.rand.nextFloat() * 3.0F);
            fb2.setLayer(1);
            fb2.setSlowDown(0.7);
            fb2.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
            ParticleEngine.addEffect(fb2);
        }
        if (flair) {
            for (int a = 0; a < 2 + this.rand.nextInt(3); a++) {
                double vx = (0.025F + this.rand.nextFloat() * 0.025F) * (this.rand.nextBoolean() ? -1 : 1);
                double vy = (0.025F + this.rand.nextFloat() * 0.025F) * (this.rand.nextBoolean() ? -1 : 1);
                double vz = (0.025F + this.rand.nextFloat() * 0.025F) * (this.rand.nextBoolean() ? -1 : 1);
                this.drawWispyMotes(x + vx * 2.0, y + vy * 2.0, z + vz * 2.0, vx, vy, vz, 15 + this.rand.nextInt(10), -0.01F);
            }
            FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
            fb.setMaxAge(10 + this.rand.nextInt(5));
            fb.setColor(1.0F, 0.9F, 1.0F);
            fb.setAlpha(1.0F, 0.0F);
            fb.setGridSize(16);
            fb.setParticles(77, 1, 1);
            fb.setScale(10.0F + this.rand.nextFloat() * 2.0F, 0.0F);
            fb.setLayer(0);
            fb.setRotationSpeed(this.rand.nextFloat(), (float)this.rand.nextGaussian());
            ParticleEngine.addEffect(fb);
        }
        for (int a = 0; a < (flair ? 2 : 0) + this.rand.nextInt(3); a++) {
            this.drawCurlyWisp(x, y, z, 0.0, 0.0, 0.0, 1.0F, (0.9F + this.rand.nextFloat() * 0.1F + r) / 2.0F, (0.1F + g) / 2.0F,
                    (0.5F + this.rand.nextFloat() * 0.1F + b) / 2.0F, 0.75F, side, a, 0, 0);
        }
    }

    public void drawCurlyWisp(double x, double y, double z, double vx, double vy, double vz, float scale, float r, float g, float b,
            float a, Direction side, int seed, int layer, int delay) {
        if (this.level() != null) {
            vx += (0.0025F + this.rand.nextFloat() * 0.005F) * (this.rand.nextBoolean() ? -1 : 1);
            vy += (0.0025F + this.rand.nextFloat() * 0.005F) * (this.rand.nextBoolean() ? -1 : 1);
            vz += (0.0025F + this.rand.nextFloat() * 0.005F) * (this.rand.nextBoolean() ? -1 : 1);
            if (side != null) {
                vx += side.getStepX() * 0.025F;
                vy += side.getStepY() * 0.025F;
                vz += side.getStepZ() * 0.025F;
            }
            FXGeneric fb2 = new FXGeneric(this.level(), x + vx * 5.0, y + vy * 5.0, z + vz * 5.0, vx, vy, vz);
            if (seed > 0 && this.rand.nextBoolean()) {
                fb2.setAngles(90.0F * (float)this.rand.nextGaussian(), 90.0F * (float)this.rand.nextGaussian());
            }
            fb2.setMaxAge(25 + this.rand.nextInt(20 + 20 * seed));
            fb2.setColor(r, g, b, 0.1F, 0.0F, 0.1F);
            fb2.setAlpha(a, 0.0F);
            fb2.setGridSize(16);
            fb2.setParticles(60 + this.rand.nextInt(4), 1, 1);
            fb2.setScale(5.0F * scale, (10.0F + this.rand.nextFloat() * 4.0F) * scale);
            fb2.setLayer(layer);
            fb2.setRotationSpeed(this.rand.nextFloat(),
                    this.rand.nextBoolean() ? -2.0F - this.rand.nextFloat() * 2.0F : 2.0F + this.rand.nextFloat() * 2.0F);
            ParticleEngine.addEffectWithDelay(fb2, delay);
        }
    }

    public void scanHighlight(BlockPos p) {
        AABB bb = this.bounds(p);
        bb = bb.move(p);
        this.scanHighlight(bb);
    }

    public void scanHighlight(Entity e) {
        AABB bb = e.getBoundingBox();
        this.scanHighlight(bb);
    }

    public void scanHighlight(AABB bb) {
        int num = Mth.ceil(bb.getSize() * 2.0);
        double ax = (bb.minX + bb.maxX) / 2.0;
        double ay = (bb.minY + bb.maxY) / 2.0;
        double az = (bb.minZ + bb.maxZ) / 2.0;
        for (Direction face : Direction.values()) {
            double mx = 0.5 + face.getStepX() * 0.51;
            double my = 0.5 + face.getStepY() * 0.51;
            double mz = 0.5 + face.getStepZ() * 0.51;
            for (int a = 0; a < num * 2; a++) {
                double x = mx;
                double y = my;
                double z = mz;
                x += this.rand.nextGaussian() * (bb.maxX - bb.minX);
                y += this.rand.nextGaussian() * (bb.maxY - bb.minY);
                z += this.rand.nextGaussian() * (bb.maxZ - bb.minZ);
                x = Mth.clamp(x, bb.minX - ax, bb.maxX - ax);
                y = Mth.clamp(y, bb.minY - ay, bb.maxY - ay);
                z = Mth.clamp(z, bb.minZ - az, bb.maxZ - az);
                float r = Mth.nextInt(this.rand, 16, 32) / 255.0F;
                float g = Mth.nextInt(this.rand, 132, 165) / 255.0F;
                float b = Mth.nextInt(this.rand, 223, 239) / 255.0F;
                this.drawSimpleSparkle(this.rand, ax + x, ay + y, az + z, 0.0, 0.0, 0.0, 0.4F + (float)this.rand.nextGaussian() * 0.1F, r,
                        g, b, this.rand.nextInt(10), 1.0F, 0.0F, 4);
            }
        }
    }

    public void drawInfusionParticles1(double x, double y, double z, BlockPos pos, ItemStack stack) {
        FXBoreParticles fb = new FXBoreParticles(this.level(), x, y, z, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5,
                (float)this.rand.nextGaussian() * 0.03F, (float)this.rand.nextGaussian() * 0.03F, (float)this.rand.nextGaussian() * 0.03F,
                stack).tinted();
        Minecraft.getInstance().particleEngine.add(fb);
    }

    public void drawInfusionParticles2(double x, double y, double z, BlockPos pos, ItemStack block) {
        FXBoreParticles fb = new FXBoreParticles(this.level(), x, y, z, pos.getX() + 0.5, pos.getY() - 0.5, pos.getZ() + 0.5, block);
        Minecraft.getInstance().particleEngine.add(fb);
    }

    public void drawInfusionParticles3(double x, double y, double z, int x2, int y2, int z2) {
        FXBoreSparkle fb = new FXBoreSparkle(this.level(), x, y, z, x2 + 0.5, y2 - 0.5, z2 + 0.5);
        fb.setColor(0.4F + this.rand.nextFloat() * 0.2F, 0.2F, 0.6F + this.rand.nextFloat() * 0.3F);
        ParticleEngine.addEffect(fb);
    }

    public void drawInfusionParticles4(double x, double y, double z, int x2, int y2, int z2) {
        FXBoreSparkle fb = new FXBoreSparkle(this.level(), x, y, z, x2 + 0.5, y2 - 0.5, z2 + 0.5);
        fb.setColor(0.2F, 0.6F + this.rand.nextFloat() * 0.3F, 0.3F);
        ParticleEngine.addEffect(fb);
    }

    /** The crumbs of one tick of digging, of which there are {@code delay}. */
    public void boreDigFx(BlockPos pos, Entity bore, ItemStack block, int delay, int wait) {
        for (int i = 0; i < 50.0F / delay; i++) {
            double x = pos.getX() + this.rand.nextFloat();
            double y = pos.getY() + this.rand.nextFloat();
            double z = pos.getZ() + this.rand.nextFloat();
            if (this.rand.nextInt(4) == 0) {
                ParticleEngine.addEffectWithDelay(new FXBoreSparkle(this.level(), x, y, z, bore.getX(), bore.getEyeY(), bore.getZ()).follow(bore), wait);
            } else if (!block.isEmpty()) {
                ParticleEngine.addEffectWithDelay(new FXBoreParticles(this.level(), x, y, z, bore.getX(), bore.getY(), bore.getZ(), block).follow(bore), wait);
            }
        }
    }

    /** A puff in the direction (x2, y2, z2), now and then with a spark. */
    public void drawVentParticles2(double x, double y, double z, double x2, double y2, double z2, int color, float scale) {
        FXVent2 fb = new FXVent2(this.level(), x, y, z, x2, y2, z2, color, scale);
        fb.setAlpha(0.4F);
        ParticleEngine.addEffect(fb);
        if (this.rand.nextInt(6) < 2) {
            this.drawGenericParticles(x, y, z, x2 / 2.0, y2 / 2.0, z2 / 2.0, 1.0F, 0.7F, 0.2F, 0.9F, true, 320, 16, 1,
                    10 + this.rand.nextInt(4), 0, 0.25F + this.rand.nextFloat() * 0.1F, 0.0F, 0);
        }
    }

    /** Rises from purifying fluid. */
    public void pureBubble(double x, double y, double z) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(10 + this.rand.nextInt(10));
        fb.setScale(this.rand.nextFloat() * 0.3F + 0.3F);
        fb.setRandomMovementScale(0.001F, 0.001F, 0.001F);
        fb.setGravity(-0.01F);
        fb.setAlpha(0.25F);
        fb.setParticle(64);
        fb.setFinalFrames(65, 66);
        ParticleEngine.addEffect(fb);
    }

    /** Swells on liquid death. */
    public void slimyBubble(double x, double y, double z, float scale) {
        FXSlimyBubble fb = new FXSlimyBubble(this.level(), x, y, z, scale);
        fb.setAlpha(0.8F);
        fb.setColor(0.3F - this.rand.nextFloat() * 0.1F, 0.0F, 0.4F + this.rand.nextFloat() * 0.1F);
        ParticleEngine.addEffect(fb);
    }

    /** Where a full urn overflows. */
    public void jarSplashFx(double x, double y, double z) {
        RandomSource random = this.level().getRandom();
        FXGeneric fb = new FXGeneric(this.level(), x + random.nextGaussian() * 0.075F, y, z + random.nextGaussian() * 0.075F,
                random.nextGaussian() * 0.015F, 0.075F + random.nextFloat() * 0.05F, random.nextGaussian() * 0.015F);
        fb.setMaxAge(20 + random.nextInt(10));
        fb.setColor(ARGB.redFloat(2650102), ARGB.greenFloat(2650102), ARGB.blueFloat(2650102));
        fb.setAlpha(0.5F);
        fb.setLoop(false);
        fb.setParticles(73, 1, 1);
        fb.setScale(0.4F + random.nextFloat() * 0.3F, 0.0F);
        fb.setLayer(1);
        fb.setGravity(0.3F);
        fb.setRotationSpeed(0.0F);
        ParticleEngine.addEffect(fb);
    }

    public void waterTrailFx(BlockPos p1, BlockPos p2, int count, int color, float scale) {
        ParticleEngine.addEffect(new FXEssentiaStream(this.level(), p1.getX() + 0.5, p1.getY() + 0.66, p1.getZ() + 0.5, p2.getX() + 0.5,
                p2.getY() + 0.5, p2.getZ() + 0.5, count, color, scale, 0, 0.2));
    }

    /** Lava spat out in front of the furnace. 1.12 gave it a motion too, which the vanilla particle ignores. */
    public void furnaceLavaFx(BlockPos pos, Direction front) {
        RandomSource random = this.level().getRandom();
        this.level().addParticle(ParticleTypes.LAVA, pos.getX() + 0.5 + (random.nextFloat() - random.nextFloat()) * 0.3F + front.getStepX(),
                pos.getY() + 0.3, pos.getZ() + 0.5 + (random.nextFloat() - random.nextFloat()) * 0.3F + front.getStepZ(), 0.0, 0.0, 0.0);
    }

    public void drawVentParticles(double x, double y, double z, double x2, double y2, double z2, int color) {
        this.drawVentParticles(x, y, z, x2, y2, z2, color, 1.0F);
    }

    public void drawVentParticles(double x, double y, double z, double x2, double y2, double z2, int color, float scale) {
        FXVent fb = new FXVent(this.level(), x, y, z, x2, y2, z2, color, scale);
        fb.setAlpha(0.4F);
        ParticleEngine.addEffect(fb);
    }

    public void spark(double d, double e, double f, float size, float r, float g, float b, float a) {
        FXGeneric fb = new FXGeneric(this.level(), d, e, f, 0.0, 0.0, 0.0);
        fb.setMaxAge(5 + this.rand.nextInt(5));
        fb.setAlpha(a);
        fb.setColor(r, g, b);
        fb.setGridSize(16);
        fb.setParticles(8 + this.rand.nextInt(3) * 16, 8, 1);
        fb.setScale(size);
        fb.setFlipped(this.rand.nextBoolean());
        ParticleEngine.addEffect(fb);
    }

    public void essentiaTrailFx(BlockPos p1, BlockPos p2, int count, int color, float scale, int ext) {
        FXEssentiaStream fb = new FXEssentiaStream(this.level(), p1.getX() + 0.5, p1.getY() + 0.5, p1.getZ() + 0.5, p2.getX() + 0.5,
                p2.getY() + 0.5, p2.getZ() + 0.5, count, color, scale, ext, 0.0);
        ParticleEngine.addEffect(fb);
    }

    public void essentiaDropFx(double x, double y, double z, float r, float g, float b, float alpha) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, this.rand.nextGaussian() * 0.005F, this.rand.nextGaussian() * 0.005F,
                this.rand.nextGaussian() * 0.005F);
        fb.setMaxAge(20 + this.rand.nextInt(10));
        fb.setColor(r, g, b);
        fb.setAlpha(alpha);
        fb.setLoop(false);
        fb.setParticles(25, 1, 1);
        fb.setScale(0.4F + this.rand.nextFloat() * 0.2F, 0.2F);
        fb.setLayer(1);
        fb.setGravity(0.01F);
        fb.setRotationSpeed(0.0F);
        ParticleEngine.addEffect(fb);
    }

    public void blockRunes2(double x, double y, double z, float r, float g, float b, int dur, float grav) {
        FXBlockRunes fb = new FXBlockRunes(this.level(), x + 0.5, y + 0.5, z + 0.5, r, g, b, dur);
        fb.setGravity(grav);
        fb.setScale((float) (0.5 + this.rand.nextGaussian() * 0.1F));
        fb.setOffsetX(0.0);
        ParticleEngine.addEffect(fb);
    }

    public void drawPedestalShield(BlockPos pos) {
        Minecraft.getInstance().particleEngine.add(
                new FXShieldRunes(this.level(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, null, 8, 0.0F, 90.0F));
    }

    public void drawLineSparkle(RandomSource random, double x, double y, double z, double x2, double y2, double z2, float scale,
            float r, float g, float b, int delay, float decay, float grav, int baseAge) {
        boolean star = random.nextFloat() < 0.2;
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(baseAge * 4 + this.rand.nextInt(baseAge));
        fb.setColor(r, g, b);
        fb.setAlpha(0.0F, 1.0F, 0.0F);
        fb.setParticles(star ? 320 : 512, 16, 1);
        fb.setLoop(true);
        fb.setGravity(grav);
        fb.setScale(scale, scale * 2.0F, scale);
        fb.setLayer(0);
        fb.setSlowDown(decay);
        fb.setRandomMovementScale(5.0E-5F, 0.0F, 5.0E-5F);
        ParticleEngine.addEffectWithDelay(fb, delay);
    }

    public void blockRunes(double x, double y, double z, float r, float g, float b, int dur, float grav) {
        FXBlockRunes fb = new FXBlockRunes(this.level(), x + 0.5, y + 0.5, z + 0.5, r, g, b, dur);
        fb.setGravity(grav);
        ParticleEngine.addEffect(fb);
    }

    public void arcLightning(double x, double y, double z, double tx, double ty, double tz, float r, float g, float b, float h) {
        if (h <= 0.0F) {
            h = 0.1F;
        }
        FXArc efa = new FXArc(this.level(), x, y, z, tx, ty, tz, r, g, b, h);
        Minecraft.getInstance().particleEngine.add(efa);
    }

    public void drawNitorCore(double x, double y, double z, double x2, double y2, double z2) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(10);
        fb.setColor(1.0F, 1.0F, 1.0F);
        fb.setAlpha(1.0F);
        fb.setParticles(457, 1, 1);
        fb.setScale(1.0F, 1.0F + (float)this.rand.nextGaussian() * 0.1F, 1.0F);
        fb.setLayer(1);
        fb.setRandomMovementScale(2.0E-4F, 2.0E-4F, 2.0E-4F);
        ParticleEngine.addEffect(fb);
    }

    public void drawNitorFlames(double x, double y, double z, double x2, double y2, double z2, int color, int a) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, x2, y2, z2);
        fb.setMaxAge(10 + this.rand.nextInt(5));
        fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        fb.setAlpha(0.66F);
        fb.setLoop(true);
        fb.setGridSize(64);
        fb.setParticles(264, 8, 1);
        fb.setScale(3.0F + this.rand.nextFloat(), 0.05F);
        fb.setRandomMovementScale(0.0025F, 0.0F, 0.0025F);
        ParticleEngine.addEffectWithDelay(fb, a);
    }

    // ---- taint ----

    /** 1.12 BlockFluxGoo.randomDisplayTick */
    public void fluxGooBubble(double x, double y, double z) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(2 + this.rand.nextInt(3));
        fb.setScale(this.rand.nextFloat() * 0.3F + 0.2F);
        fb.setColor(1.0F, 0.0F, 0.5F);
        fb.setRandomMovementScale(0.001F, 0.001F, 0.001F);
        fb.setGravity(-0.01F);
        fb.setAlpha(0.25F);
        fb.setParticle(64);
        fb.setFinalFrames(65, 66);
        ParticleEngine.addEffect(fb);
    }

    /** What rises from the top of a taint seed. */
    public void drawTaintParticles(double x, double y, double z, double vx, double vy, double vz, float scale) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, vx, vy, vz);
        fb.setMaxAge(80 + this.rand.nextInt(20));
        fb.setColor(0.4F + this.rand.nextFloat() * 0.2F, 0.1F + this.rand.nextFloat() * 0.3F, 0.5F + this.rand.nextFloat() * 0.2F);
        fb.setAlpha(0.75F, 0.0F);
        fb.setGridSize(16);
        fb.setParticles(57 + this.rand.nextInt(3), 1, 1);
        fb.setScale(scale, scale / 4.0F);
        fb.setLayer(1);
        fb.setSlowDown(0.975F);
        fb.setGravity(0.2F);
        fb.setRotationSpeed(this.rand.nextFloat(), this.rand.nextBoolean() ? -1.0F : 1.0F);
        ParticleEngine.addEffect(fb);
    }

    public void drawLightningFlash(double x, double y, double z, float r, float g, float b, float alpha, float scale) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(5 + this.rand.nextInt(5));
        fb.setGridSize(16);
        fb.setColor(r, g, b);
        fb.setAlpha(alpha, 0.0F);
        fb.setParticles(108 + this.rand.nextInt(4), 1, 1);
        fb.setScale(scale);
        fb.setLayer(0);
        fb.setRotationSpeed(this.rand.nextFloat(), 0.0F);
        ParticleEngine.addEffect(fb);
    }

    public Object swarmParticleFX(Entity target, float speed, float turnSpeed, float weight) {
        FXSwarm fx = new FXSwarm(this.level(), target.getX() + (this.rand.nextFloat() - this.rand.nextFloat()) * 2.0F,
                target.getY() + (this.rand.nextFloat() - this.rand.nextFloat()) * 2.0F,
                target.getZ() + (this.rand.nextFloat() - this.rand.nextFloat()) * 2.0F, target,
                0.8F + this.rand.nextFloat() * 0.2F, this.rand.nextFloat() * 0.4F, 1.0F - this.rand.nextFloat() * 0.2F, speed, turnSpeed, weight);
        ParticleEngine.addEffect(fx);
        return fx;
    }

    public boolean isAlive(Object particle) {
        return ((Particle) particle).isAlive();
    }

    private FXBreakingFade slimeBall(double x, double y, double z, float r, float g, float b, float alpha) {
        FXBreakingFade fx = new FXBreakingFade(this.level(), x, y, z);
        fx.setColor(r, g, b);
        fx.setAlpha(alpha);
        return fx;
    }

    public void taintsplosionFX(Entity e) {
        double y = e.getY() + this.rand.nextFloat() * e.getBbHeight();
        FXBreakingFade fx = this.rand.nextBoolean() ? this.slimeBall(e.getX(), y, e.getZ(), 0.6F, 0.0F, 0.3F, 0.4F)
                : this.slimeBall(e.getX(), y, e.getZ(), 0.3F, 0.0F, 0.3F, 0.6F);
        fx.boom();
        Minecraft.getInstance().particleEngine.add(fx);
    }

    public void bottleTaintBreak(double x, double y, double z) {
        for (int i = 0; i < 8; i++) {
            this.level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, ModItems.BOTTLE_TAINT.get()), x, y, z,
                    this.rand.nextGaussian() * 0.15, this.rand.nextDouble() * 0.2, this.rand.nextGaussian() * 0.15);
        }
        this.level().playLocalSound(x, y, z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1.0F, this.rand.nextFloat() * 0.1F + 0.9F, false);
    }

    /** Around a tentacle that comes out of the ground. */
    public void tentacleAriseFX(Entity e) {
        BlockState below = this.level().getBlockState(e.blockPosition().below());
        for (int i = 0; i < 2.0F * e.getBbHeight(); i++) {
            Vec3 at = this.around(e, Mth.PI * e.getBbHeight(), e.getBbHeight() * 0.25F);
            Minecraft.getInstance().particleEngine.add(this.slimeBall(at.x, e.getY(), at.z, 0.4F, 0.0F, 0.4F, 0.5F));
            if (!below.isAir()) {
                at = this.around(e, Mth.PI * e.getBbHeight(), e.getBbHeight() * 0.25F);
                this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, below), at.x, e.getY(), at.z, 0.0, 0.0, 0.0);
            }
        }
    }

    public void slimeJumpFX(Entity e, int size) {
        Vec3 at = this.around(e, Mth.TWO_PI, size * 0.5F);
        Minecraft.getInstance().particleEngine.add(this.slimeBall(at.x, at.y, at.z, 0.7F, 0.0F, 1.0F, 0.4F));
    }

    public void taintLandFX(Entity e) {
        Vec3 at = this.around(e, Mth.TWO_PI, 1.0F);
        Minecraft.getInstance().particleEngine.add(this.slimeBall(at.x, at.y, at.z, 0.1F, 0.0F, 0.1F, 0.4F));
    }

    private Vec3 around(Entity e, float turn, float radius) {
        float angle = this.rand.nextFloat() * turn;
        float distance = (this.rand.nextFloat() * 0.5F + 0.5F) * radius;
        return new Vec3(e.getX() + Mth.sin(angle) * distance, e.getBoundingBox().getCenter().y, e.getZ() + Mth.cos(angle) * distance);
    }

    // ---- wisps ----

    public void drawWispParticles(double x, double y, double z, int color) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(10 + this.rand.nextInt(5));
        fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        fb.setAlpha(0.5F);
        fb.setLoop(true);
        fb.setGridSize(64);
        fb.setParticles(264, 8, 1);
        fb.setScale(1.0F + this.rand.nextFloat() * 0.25F, 0.05F);
        fb.setWind(2.5E-4);
        fb.setRandomMovementScale(0.0025F, 0.0F, 0.0025F);
        ParticleEngine.addEffect(fb);
    }

    public void cultistSpawn(double x, double y, double z, double vx, double vy, double vz) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, vx, vy, vz);
        fb.setMaxAge(10 + this.level().getRandom().nextInt(10));
        fb.setColor(1.0F, 1.0F, 1.0F, 0.6F, 0.0F, 0.0F);
        fb.setAlpha(0.8F);
        fb.setGridSize(16);
        fb.setParticles(160, 6, 1);
        fb.setScale(3.0F + this.level().getRandom().nextFloat() * 2.0F);
        fb.setLayer(1);
        ParticleEngine.addEffect(fb);
    }

    public void burst(double x, double y, double z, float size) {
        FXGeneric fb = new FXGeneric(this.level(), x, y, z, 0.0, 0.0, 0.0);
        fb.setMaxAge(31);
        fb.setGridSize(16);
        fb.setParticles(208, 31, 1);
        fb.setScale(size);
        ParticleEngine.addEffect(fb);
    }

    public void arcBolt(Vec3 from, Vec3 to, int color, float width) {
        Minecraft.getInstance().particleEngine.add(new FXBolt(this.level(), from.x, from.y, from.z, to.x, to.y, to.z,
                ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), width));
    }

    // ---- tools

    public void drawSlash(double x, double y, double z, double x2, double y2, double z2, int dur) {
        ParticleEngine.addEffect(new FXPlane(this.level(), x, y, z, x2, y2, z2, dur));
    }

    public void wispFXEG(double x, double y, double z, Entity target) {
        for (int i = 0; i < 2; i++) {
            ParticleEngine.addEffect(new FXWispEG(this.level(), x, y, z, target));
        }
    }

    public void smokeSpiral(double x, double y, double z, float rad, int start, int miny, int color) {
        FXSmokeSpiral fx = new FXSmokeSpiral(this.level(), x, y, z, rad, start, miny);
        fx.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        ParticleEngine.addEffect(fx);
    }

    /** 1.12 PacketFXScanSource.startScan: every vein within reach lights up, the near ones first. */
    public void scanOres(BlockPos pos, int size) {
        int range = 4 + size * 4;
        Set<BlockPos> left = new LinkedHashSet<>();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-range, -range, -range), pos.offset(range, range, range))) {
            if (BlockUtils.isOreBlock(this.level().getBlockState(near))) {
                left.add(near.immutable());
            }
        }
        while (!left.isEmpty()) {
            BlockPos start = left.iterator().next();
            BlockState ore = this.level().getBlockState(start);
            List<BlockPos> vein = new ArrayList<>(List.of(start));
            left.remove(start);
            Vec3 sum = Vec3.ZERO;
            for (int i = 0; i < vein.size(); i++) {
                BlockPos at = vein.get(i);
                sum = sum.add(at.getCenter());
                for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                    if (this.level().getBlockState(next) == ore && left.remove(next)) {
                        vein.add(next.immutable());
                    }
                }
            }
            Vec3 middle = sum.scale(1.0 / vein.size());
            int color = oreColor(ore);
            FXGeneric fb = new FXGeneric(this.level(), middle.x, middle.y, middle.z, 0.0, 0.0, 0.0);
            fb.setMaxAge(44);
            fb.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
            fb.setAlpha(0.0F, 1.0F, 0.8F, 0.0F);
            fb.setParticles(240, 15, 1);
            fb.setGridSize(16);
            fb.setLoop(true);
            fb.setScale(9.0F);
            boolean dark = (ARGB.redFloat(color) + ARGB.greenFloat(color) + ARGB.blueFloat(color)) / 3.0F < 0.25F;
            fb.setLayer(dark ? 3 : 2);
            fb.setRotationSpeed(0.0F);
            ParticleEngine.addEffectWithDelay(fb, (int) (middle.distanceTo(pos.getCenter()) * 3.0));
        }
    }

    private static final int UNKNOWN_ORE = 0xC0C0C0;
    private static final Map<String, Integer> ORE_COLORS = Map.ofEntries(
            Map.entry("ores/iron", 14200723), Map.entry("ores/coal", 1052688), Map.entry("ores/redstone", 16711680),
            Map.entry("ores/gold", 16576075), Map.entry("ores/lapis", 1328572), Map.entry("ores/diamond", 6155509),
            Map.entry("ores/emerald", 1564002), Map.entry("ores/quartz", 15064789), Map.entry("ores/silver", 14342653),
            Map.entry("ores/tin", 15724539), Map.entry("ores/copper", 16620629), Map.entry("ores/amber", 16626469),
            Map.entry("ores/cinnabar", 10159368));

    private static int oreColor(BlockState ore) {
        return ore.typeHolder().tags().map(tag -> ORE_COLORS.get(tag.location().getPath())).filter(Objects::nonNull).findFirst().orElse(UNKNOWN_ORE);
    }
}
