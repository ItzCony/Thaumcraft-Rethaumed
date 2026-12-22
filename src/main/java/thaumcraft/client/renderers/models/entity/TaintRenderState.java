package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the models of the taint seeds and the tentacles need to know. */
public class TaintRenderState extends LivingEntityRenderState {
    public int hurtTime;
    /** EntityTaintSeed.attackAnim or EntityTaintacle.flailIntensity */
    public float swing;

    /** How far it still has to come out of the ground, in blocks. */
    float sunk() {
        float rise = this.boundingBoxHeight * 10.0F;
        int ticks = (int) this.ageInTicks;
        return ticks < rise ? (rise - ticks) / rise * this.boundingBoxHeight : 0.0F;
    }
}
