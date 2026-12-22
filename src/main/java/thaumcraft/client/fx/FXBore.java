package thaumcraft.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 FXBoreParticles (crumbs of an item) and FXBoreSparkle: flies to a target. The way there is passed in place
 * of the speed.
 */
public class FXBore extends SingleQuadParticle {
    private final Vec3 target;
    private final Layer layer;
    private final float wobble;
    /** Twinkling frames of a sparkle; null for a crumb, which shows a quarter of the item texture. */
    private final @Nullable SpriteSet sprites;
    private final float uo;
    private final float vo;

    private FXBore(ClientLevel level, double x, double y, double z, Vec3 way, TextureAtlasSprite sprite, @Nullable SpriteSet sprites) {
        super(level, x, y, z, sprite);
        this.target = new Vec3(x, y, z).add(way);
        this.sprites = sprites;
        this.layer = sprites != null ? FXGeneric.ADDITIVE : Layer.bySprite(sprite);
        this.wobble = sprites != null ? 0.01F : 0.005F;
        this.uo = this.random.nextFloat() * 3.0F;
        this.vo = this.random.nextFloat() * 3.0F;
        this.quadSize = 0.1F * (sprites != null ? this.random.nextFloat() * 0.5F + 0.5F : this.random.nextFloat() * 0.3F + 0.4F);
        int base = Math.max(1, (int) (way.length() * 10.0));
        this.lifetime = base / 2 + this.random.nextInt(base);
        double speed = sprites != null ? 0.01 : 0.03;
        this.setParticleSpeed(this.random.nextGaussian() * speed, this.random.nextGaussian() * speed, this.random.nextGaussian() * speed);
        this.setSize(0.1F, 0.1F);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime || BlockPos.containing(this.x, this.y, this.z).equals(BlockPos.containing(this.target))) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        Vec3 way = this.target.subtract(this.x, this.y, this.z);
        double distance = way.length();
        double max = Math.min(0.25, distance / 15.0);
        if (distance < 2.0) {
            this.quadSize *= 0.9F;
        }
        way = way.normalize().scale(max);
        this.xd = Mth.clamp(this.xd * 0.985 + way.x, -max, max) + this.random.nextGaussian() * this.wobble;
        this.yd = Mth.clamp(this.yd * 0.95 + way.y, -max, max) + this.random.nextGaussian() * this.wobble;
        this.zd = Mth.clamp(this.zd * 0.985 + way.z, -max, max) + this.random.nextGaussian() * this.wobble;
        if (this.sprites != null) {
            this.setSprite(this.sprites.get(this.age % 4, 3));
        }
    }

    @Override
    public float getQuadSize(float partialTick) {
        return this.sprites != null ? this.quadSize * (Mth.sin(this.age / 3.0F) * 0.5F + 1.0F) : this.quadSize;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return this.sprites != null ? LightCoordsUtil.FULL_BRIGHT : super.getLightCoords(partialTick);
    }

    @Override
    protected Layer getLayer() {
        return this.layer;
    }

    @Override
    protected float getU0() {
        return this.sprites != null ? super.getU0() : this.sprite.getU((this.uo + 1.0F) / 4.0F);
    }

    @Override
    protected float getU1() {
        return this.sprites != null ? super.getU1() : this.sprite.getU(this.uo / 4.0F);
    }

    @Override
    protected float getV0() {
        return this.sprites != null ? super.getV0() : this.sprite.getV(this.vo / 4.0F);
    }

    @Override
    protected float getV1() {
        return this.sprites != null ? super.getV1() : this.sprite.getV((this.vo + 1.0F) / 4.0F);
    }

    public static ParticleProvider<ColorParticleOption> sparkle(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXBore fx = new FXBore(level, x, y, z, new Vec3(xd, yd, zd), sprites.first(), sprites);
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            return fx;
        };
    }

    public static class ItemProvider extends BreakingItemParticle.ItemParticleProvider<ItemParticleOption> {
        @Override
        public Particle createParticle(ItemParticleOption option, ClientLevel level, double x, double y, double z,
                double xd, double yd, double zd, RandomSource random) {
            FXBore fx = new FXBore(level, x, y, z, new Vec3(xd, yd, zd), this.getSprite(option.getItem(), level, random), null);
            fx.setAlpha(0.3F);
            return fx;
        }
    }
}
