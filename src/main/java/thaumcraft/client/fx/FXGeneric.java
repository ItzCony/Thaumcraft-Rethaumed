package thaumcraft.client.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;

/**
 * Port of 1.12.2 FXGeneric (and FXFireMote): an animated sprite whose size and opacity run evenly from a start to an
 * end value. The providers are the matching FXDispatcher methods.
 */
public class FXGeneric extends SingleQuadParticle {
    /** 1.12 particle layer 0: additive blending, no depth writes. */
    public static final RenderPipeline ADDITIVE_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/additive_particle"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();
    static final Layer ADDITIVE = new Layer(true, TextureAtlas.LOCATION_PARTICLES, ADDITIVE_PIPELINE);

    private final SpriteSet sprites;
    private final Layer layer;
    /** Run through this many sprites over and over, one per tick; 0 runs through them once per life. */
    private int loopFrames;
    /** The first of the looped sprites, and how many there are in all when that is more than one loop. */
    private int firstFrame;
    private int frames;
    /** One of the three sparks of 8 frames, -1 for the other particles. */
    private int sparkRow = -1;
    /** Fade in over the first third of the life and out over the last. */
    private boolean fade;
    /** Opacity at even intervals of the life, in place of the start and end value. */
    private float @Nullable [] alphas;
    /** Ticks before the life begins. */
    private int delay;
    private boolean glowing;
    private float startScale = 1.0F;
    private float endScale = 1.0F;
    private float startAlpha = 1.0F;
    private float endAlpha = 1.0F;
    private float randomX;
    private float randomY;
    private float randomZ;

    private FXGeneric(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites, Layer layer) {
        super(level, x, y, z, sprites.first());
        this.setParticleSpeed(xd, yd, zd);
        this.setSize(0.1F, 0.1F);
        this.sprites = sprites;
        this.layer = layer;
    }

    private void setScale(float start, float end) {
        this.startScale = start;
        this.endScale = end;
    }

    private void setRandomMovementScale(float x, float y, float z) {
        this.randomX = x;
        this.randomY = y;
        this.randomZ = z;
    }

    @Override
    public void tick() {
        if (this.delay-- > 0) {
            return;
        }
        super.tick();
        this.xd += this.random.nextGaussian() * this.randomX;
        this.yd += this.random.nextGaussian() * this.randomY;
        this.zd += this.random.nextGaussian() * this.randomZ;
        this.updateSprite();
    }

    private void updateSprite() {
        if (this.sparkRow >= 0) {
            this.setSprite(this.sprites.get(this.sparkRow * 8 + Math.min(this.age * 8 / this.lifetime, 7), 23));
        } else if (this.loopFrames > 0) {
            this.setSprite(this.sprites.get(this.firstFrame + this.age % this.loopFrames, Math.max(this.frames, this.loopFrames) - 1));
        } else {
            this.setSpriteFromAge(this.sprites);
        }

        float life = (float) this.age / this.lifetime;
        this.alpha = Mth.lerp(life, this.startAlpha, this.endAlpha);
        if (this.alphas != null) {
            float at = Math.min(life, 1.0F) * (this.alphas.length - 1);
            int i = Math.min((int) at, this.alphas.length - 2);
            this.alpha = Mth.lerp(at - i, this.alphas[i], this.alphas[i + 1]);
        }
        if (this.fade) {
            this.alpha *= Mth.clamp(3.0F * Math.min(life, 1.0F - life), 0.0F, 1.0F);
        }
    }

    @Override
    public float getQuadSize(float partialTick) {
        return 0.1F * Mth.lerp(Math.min(1.0F, (this.age + partialTick) / this.lifetime), this.startScale, this.endScale);
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return this.glowing ? LightCoordsUtil.FULL_BRIGHT : super.getLightCoords(partialTick);
    }

    @Override
    protected Layer getLayer() {
        return this.layer;
    }

    // ------------------------------------------------------------------ FXDispatcher

    public static ParticleProvider<ColorParticleOption> nitorFlame(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, ADDITIVE);
            fx.setLifetime(10 + random.nextInt(5));
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            fx.startAlpha = fx.endAlpha = 0.66F;
            fx.loopFrames = 8;
            fx.setScale(3.0F + random.nextFloat(), 0.05F);
            fx.setRandomMovementScale(0.0025F, 0.0F, 0.0025F);
            fx.updateSprite();
            return fx;
        };
    }

    public static ParticleProvider<SimpleParticleType> nitorCore(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, Layer.TRANSLUCENT);
            fx.setLifetime(10);
            fx.setRandomMovementScale(2.0E-4F, 2.0E-4F, 2.0E-4F);
            fx.updateSprite();
            return fx;
        };
    }

    public static ParticleProvider<ColorParticleOption> alumentumTrail(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, Layer.TRANSLUCENT);
            fx.setLifetime(14);
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            fx.startAlpha = 0.5F;
            fx.endAlpha = 0.0F;
            fx.glowing = true;
            fx.setScale(4.0F, 0.0F);
            fx.updateSprite();
            return fx;
        };
    }

    public static ParticleProvider<SimpleParticleType> alumentumSpark(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, Layer.TRANSLUCENT);
            fx.setLifetime(8);
            fx.startAlpha = fx.endAlpha = 0.7F;
            fx.setScale(0.3F, 0.3F);
            fx.updateSprite();
            return fx;
        };
    }

    public static ParticleProvider<ColorParticleOption> wispyMote(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, ADDITIVE);
            fx.setLifetime((int) (10 + 5 * random.nextFloat()));
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            fx.startAlpha = fx.endAlpha = 0.6F;
            fx.fade = true;
            fx.loopFrames = 16;
            fx.setScale(1.0F, 0.5F);
            fx.setRandomMovementScale(0.0025F, 0.0F, 0.0025F);
            fx.updateSprite();
            return fx;
        };
    }

    /** 1.12 drawSimpleSparkle with the values of scanHighlight. */
    public static ParticleProvider<ColorParticleOption> sparkle(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, xd, yd, zd, sprites, ADDITIVE);
            fx.setLifetime(16 + random.nextInt(4));
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            fx.alphas = new float[6 + random.nextInt(fx.lifetime / 3)];
            for (int i = 1; i < fx.alphas.length - 1; i++) {
                fx.alphas[i] = random.nextFloat();
            }
            fx.loopFrames = 16;
            fx.frames = 32;
            fx.firstFrame = random.nextFloat() < 0.2F ? 16 : 0;
            fx.delay = random.nextInt(10);
            float size = 0.4F + (float) random.nextGaussian() * 0.1F;
            fx.setScale(size, size * 2.0F);
            fx.setRandomMovementScale(5.0E-4F, 0.001F, 5.0E-4F);
            fx.updateSprite();
            return fx;
        };
    }

    public static ParticleProvider<ColorParticleOption> spark(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXGeneric fx = new FXGeneric(level, x, y, z, 0.0, 0.0, 0.0, sprites, ADDITIVE);
            fx.setLifetime(5 + random.nextInt(5));
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            fx.startAlpha = fx.endAlpha = 0.8F;
            fx.glowing = true;
            fx.sparkRow = random.nextInt(3);
            float size = 2.0F + random.nextFloat() * 3.0F;
            fx.setScale(size, size);
            fx.updateSprite();
            return fx;
        };
    }
}
