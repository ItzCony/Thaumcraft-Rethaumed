package thaumcraft.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** Port of 1.12.2 FXBreakingFade: a scrap of a slime ball that fades away. */
public class FXBreakingFade extends FXParticle {
    private final TextureAtlasSprite sprite;
    /** The quarter of the picture that is seen starts here. */
    private final float u = this.random.nextFloat() * 3.0F / 4.0F;
    private final float v = this.random.nextFloat() * 3.0F / 4.0F;

    public FXBreakingFade(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).getSprite(Identifier.withDefaultNamespace("item/slime_ball"));
        this.scale = this.random.nextFloat() * 0.5F + 0.5F;
        this.gravity = 1.0F;
        this.lifetime = (int) (66.0F / (this.random.nextFloat() * 0.9F + 0.1F));
        this.setParticleSpeed((Math.random() * 2.0 - 1.0) * 0.4, (Math.random() * 2.0 - 1.0) * 0.4, (Math.random() * 2.0 - 1.0) * 0.4);
        this.burst(0.4);
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    /** Flies off in a random direction. */
    public void boom() {
        this.setParticleSpeed(Math.random() * 2.0 - 1.0, Math.random() * 2.0 - 1.0, Math.random() * 2.0 - 1.0);
        this.burst(0.964);
    }

    private void burst(double power) {
        double speed = (Math.random() + Math.random() + 1.0) * 0.15 * power / Math.sqrt(this.xd * this.xd + this.yd * this.yd + this.zd * this.zd);
        this.setParticleSpeed(this.xd * speed, this.yd * speed + 0.1, this.zd * speed);
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float fade = 1.0F - (float) this.age / this.lifetime;
        square(state, ParticleEngine.lit(TextureAtlas.LOCATION_ITEMS), this.fromCamera(camera, partialTick), this.facing(camera, partialTick), 0.1F * this.scale,
                this.sprite.getU(this.u), this.sprite.getV(this.v), this.sprite.getU(this.u + 0.25F), this.sprite.getV(this.v + 0.25F),
                color(this.red, this.green, this.blue, this.alpha * fade), this.getLightCoords(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.litGroup();
    }
}
