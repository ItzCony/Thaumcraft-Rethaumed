package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.client.renderers.models.entity.ModelEldritchGuardian;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.monster.boss.EntityEldritchWarden;
import thaumcraft.common.world.biomes.BiomeHandler;

/** Port of 1.12.2 RenderEldritchGuardian: the guardian fades with the distance, the warden rises from the ground. */
public class RenderEldritchGuardian extends MobRenderer<Monster, RenderEldritchGuardian.State, ModelEldritchGuardian> {
    private static final Identifier GUARDIAN = id("textures/entity/eldritch_guardian.png");
    private static final Identifier WARDEN = id("textures/entity/eldritch_warden.png");
    private static final float FAINT = 0.6F;
    private static final double NEAR_SQUARED = 256.0;
    /** The translucent entities of vanilla, which leave out what is fainter than a tenth. 1.12 drew all of it. */
    public static final RenderPipeline GHOST = RenderPipelines.ENTITY_SOLID.toBuilder().withLocation(id("pipeline/ghost"))
            .withShaderDefine("ALPHA_CUTOUT", 1.0F / 255.0F).withShaderDefine("PER_FACE_LIGHTING")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withCull(false).build();
    private static final RenderType TYPE_GUARDIAN = ghost(GUARDIAN);
    private static final RenderType TYPE_WARDEN = ghost(WARDEN);
    private static final RenderType TYPE_EYE = RenderType.create("thaumcraft_warden_eye", RenderSetup.builder(ParticleEngine.LIT_ADDITIVE)
            .withTexture("Sampler0", WARDEN).useLightmap().createRenderSetup());

    public static class State extends ModelEldritchGuardian.State {
        float alpha;
        /** How much of the warden is still in the ground, in blocks. */
        float sunk;
        boolean warden;
    }

    public RenderEldritchGuardian(EntityRendererProvider.Context context, float shadow) {
        super(context, new ModelEldritchGuardian(), shadow);
        this.addLayer(new Eye(this));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static RenderType ghost(Identifier texture) {
        return RenderType.create("thaumcraft_ghost", RenderSetup.builder(GHOST).withTexture("Sampler0", texture).useLightmap().useOverlay()
                .affectsCrumbling().sortOnUpload().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Monster mob, State state, float partialTicks) {
        super.extractRenderState(mob, state, partialTicks);
        state.alpha = 1.0F;
        state.sunk = 0.0F;
        state.warden = false;
        if (mob instanceof EntityEldritchWarden warden) {
            state.warden = true;
            state.sunk = warden.getBbHeight() * warden.getSpawnTimer() / EntityEldritchWarden.RISE_TIME;
            state.liftLeft = warden.armLiftL;
            state.liftRight = warden.armLiftR;
        } else if (mob instanceof EntityEldritchGuardian guardian) {
            state.liftLeft = guardian.armLiftL;
            state.liftRight = guardian.armLiftR;
            Entity viewer = Minecraft.getInstance().getCameraEntity();
            if (viewer != null && !BiomeHandler.isOuterLands(guardian.level())) {
                double fade = (guardian.level().getDifficulty() == Difficulty.HARD ? 576.0 : 1024.0) - NEAR_SQUARED;
                state.alpha = (float) (1.0 - Mth.clamp(guardian.distanceToSqr(viewer) - NEAR_SQUARED, 0.0, fade) / fade) * FAINT;
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, -state.sunk, 0.0F);
        super.submit(state, poseStack, collector, camera);
        poseStack.popPose();
    }

    @Override
    protected @Nullable RenderType getRenderType(State state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return isBodyVisible && !forceTransparent ? state.warden ? TYPE_WARDEN : TYPE_GUARDIAN : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    @Override
    protected int getModelTint(State state) {
        return ARGB.white(state.alpha);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.warden ? WARDEN : GUARDIAN;
    }

    /** What looks out of the hood of the warden. */
    private static class Eye extends RenderLayer<State, ModelEldritchGuardian> {
        private final ModelPart eye = ModelEldritchGuardian.bakeEye();

        Eye(RenderLayerParent<State, ModelEldritchGuardian> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, State state, float yRot, float xRot) {
            if (!state.warden || state.isInvisible) {
                return;
            }
            int light = (int) (195.0F + Mth.sin((int) state.ageInTicks / 3.0F) * 15.0F + 15.0F);
            poseStack.pushPose();
            poseStack.scale(1.01F, 1.01F, 1.01F);
            poseStack.translate(0.0F, -6.0F / 16.0F, 0.0F);
            poseStack.mulPose(new Quaternionf().rotationZYX(0.0F, yRot * Mth.DEG_TO_RAD, xRot * Mth.DEG_TO_RAD));
            collector.order(1).submitModelPart(this.eye, poseStack, TYPE_EYE, light, OverlayTexture.NO_OVERLAY, null);
            poseStack.popPose();
        }
    }
}
