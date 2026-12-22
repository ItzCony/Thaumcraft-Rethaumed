package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FXBoreParticles: a crumb of an item that flies to a target. */
public class FXBoreParticles extends FXBoreSparkle {
    /** Remembers its first layer, whose tint is the 1.12 colour of the item. */
    private static final class TintedState extends ItemStackRenderState {
        private @Nullable LayerRenderState first;

        @Override
        public LayerRenderState newLayer() {
            LayerRenderState layer = super.newLayer();
            if (this.first == null) {
                this.first = layer;
            }
            return layer;
        }
    }

    private final TintedState item = new TintedState();
    private final TextureAtlasSprite sprite;
    /** The crumb is a quarter of the picture from here on, in both directions. */
    private final float jitterX = this.random.nextFloat() * 3.0F;
    private final float jitterY = this.random.nextFloat() * 3.0F;

    public FXBoreParticles(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, ItemStack stack) {
        super(level, x, y, z, tx, ty, tz);
        this.wobble = 0.005;
        this.scale = this.random.nextFloat() * 0.3F + 0.4F;
        this.setColor(0.6F, 0.6F, 0.6F);
        Minecraft mc = Minecraft.getInstance();
        mc.getItemModelResolver().updateForTopItem(this.item, stack, ItemDisplayContext.GROUND, level, null, 0);
        Material.Baked material = this.item.pickParticleMaterial(this.random);
        this.sprite = material != null ? material.sprite() : mc.getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).missingSprite();
    }

    public FXBoreParticles(ClientLevel level, double x, double y, double z, double tx, double ty, double tz, double sx, double sy, double sz, ItemStack stack) {
        this(level, x, y, z, tx, ty, tz, stack);
        this.setParticleSpeed(this.xd + sx, this.yd + sy, this.zd + sz);
    }

    /** 1.12 getObjectColor. */
    public FXBoreParticles tinted() {
        if (this.item.first != null && !this.item.first.tintLayers().isEmpty()) {
            int tint = this.item.first.tintLayers().getInt(0);
            this.setColor(this.red * ARGB.redFloat(tint), this.green * ARGB.greenFloat(tint), this.blue * ARGB.blueFloat(tint));
        }
        return this;
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        square(state, SingleQuadParticle.Layer.bySprite(this.sprite), this.fromCamera(camera, partialTick), this.facing(camera, partialTick), 0.1F * this.scale,
                this.sprite.getU(this.jitterX / 4.0F), this.sprite.getV(this.jitterY / 4.0F),
                this.sprite.getU((this.jitterX + 1.0F) / 4.0F), this.sprite.getV((this.jitterY + 1.0F) / 4.0F),
                color(this.red, this.green, this.blue, 1.0F), this.getLightCoords(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.litGroup();
    }
}
