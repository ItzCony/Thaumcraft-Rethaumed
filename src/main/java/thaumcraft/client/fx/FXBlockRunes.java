package thaumcraft.client.fx;

import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Quaternionf;

/** Port of 1.12.2 FXBlockRunes: a rune that rises along one side of a block. */
public class FXBlockRunes extends SingleQuadParticle {
    private final Quaternionf rotation;

    private FXBlockRunes(ClientLevel level, double x, double y, double z, Direction side, float across, TextureAtlasSprite sprite) {
        super(level, x + side.getStepX() * 0.51 - side.getStepZ() * across, y, z + side.getStepZ() * 0.51 + side.getStepX() * across, sprite);
        this.rotation = Axis.YP.rotationDegrees(-side.toYRot()).rotateZ((float) (Math.PI / 2));
        this.quadSize = 0.15F * (float) (1.0 + this.random.nextGaussian() * 0.1);
        this.lifetime = 75;
        this.alpha = 0.0F;
        this.hasPhysics = false;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        float threshold = this.lifetime / 5.0F;
        this.alpha = 0.5F * (this.age <= threshold ? this.age / threshold : (float) (this.lifetime - this.age) / this.lifetime);
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        this.yd += 0.04 * 0.03;
        this.setPos(this.x, this.y + this.yd, this.z);
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return (target, camera, partialTick) -> target.set(this.rotation);
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return FXGeneric.ADDITIVE;
    }

    public static ParticleProvider<ColorParticleOption> provider(SpriteSet sprites) {
        return (option, level, x, y, z, xd, yd, zd, random) -> {
            FXBlockRunes fx = new FXBlockRunes(level, x, y + random.nextFloat() * 0.2F, z,
                    Direction.from2DDataValue(random.nextInt(4)), random.nextFloat() * 0.6F - 0.3F, sprites.get(random));
            fx.setColor(option.getRed(), option.getGreen(), option.getBlue());
            return fx;
        };
    }
}
