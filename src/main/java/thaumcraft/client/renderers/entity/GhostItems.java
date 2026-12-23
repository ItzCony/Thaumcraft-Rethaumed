package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import thaumcraft.mixin.RenderSetupAccessor;
import thaumcraft.mixin.RenderTypeAccessor;
import thaumcraft.mixin.TextureBindingAccessor;

/** Items choose their own render types; this draws them with the given one and tint instead. What no item needs is left out. */
record GhostItems(SubmitNodeCollector collector, Function<Identifier, RenderType> type, int tint) implements SubmitNodeCollector {
    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return this;
    }

    @Override
    public void submitItem(PoseStack poseStack, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, List<BakedQuad> quads,
            ItemStackRenderState.FoilType foil) {
        for (BakedQuad quad : quads) {
            int index = quad.materialInfo().tintIndex();
            QuadInstance instance = new QuadInstance();
            instance.setLightCoords(light);
            instance.setOverlayCoords(overlay);
            instance.setColor(index >= 0 && index < tints.length ? ARGB.multiply(tints[index], this.tint) : this.tint);
            this.collector.submitCustomGeometry(poseStack, this.type.apply(quad.materialInfo().sprite().atlasLocation()),
                    (pose, buffer) -> buffer.putBakedQuad(pose, quad, instance));
        }
    }

    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType original, int light, int overlay, int color,
            @Nullable TextureAtlasSprite sprite, int outline, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        this.submit(poseStack, original, sprite, (pose, buffer) -> {
            model.setupAnim(state);
            model.renderToBuffer(pose, buffer, light, overlay, ARGB.multiply(color, this.tint));
        });
    }

    @Override
    public void submitModelPart(ModelPart part, PoseStack poseStack, RenderType original, int light, int overlay, @Nullable TextureAtlasSprite sprite,
            boolean sheeted, boolean foil, int color, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, int outline) {
        this.submit(poseStack, original, sprite, (pose, buffer) -> part.render(pose, buffer, light, overlay, ARGB.multiply(color, this.tint)));
    }

    private interface Geometry {
        void render(PoseStack pose, VertexConsumer buffer);
    }

    private void submit(PoseStack poseStack, RenderType original, @Nullable TextureAtlasSprite sprite, Geometry geometry) {
        Object binding = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) original).thaumcraft$setup()).thaumcraft$textures().get("Sampler0");
        if (binding == null) {
            return; // the end portal and the like have no picture of their own
        }
        this.collector.submitCustomGeometry(poseStack, this.type.apply(((TextureBindingAccessor) binding).thaumcraft$location()), (pose, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(pose);
            geometry.render(stack, sprite == null ? buffer : sprite.wrap(buffer));
        });
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType original, CustomGeometryRenderer renderer) {}

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {}

    @Override
    public void submitNameTag(PoseStack poseStack, @Nullable Vec3 at, int offset, Component name, boolean seeThrough, int light, double distance,
            CameraRenderState camera) {}

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color,
            int background, int outline) {}

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState state, Quaternionf rotation) {}

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leash) {}

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState block) {}

    @Override
    public void submitBlockModel(PoseStack poseStack, RenderType original, List<BlockStateModelPart> parts, int[] tints, int light, int overlay, int outline) {}

    @Override
    public void submitBreakingBlockModel(PoseStack poseStack, BlockStateModel model, long seed, int progress) {}

    @Override
    public void submitParticleGroup(ParticleGroupRenderer renderer) {}
}
