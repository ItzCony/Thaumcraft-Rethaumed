package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.renderers.entity.RenderWisp;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;

/** Port of 1.12.2 TileFocalManipulatorRenderer: the focus turns above, and the crystals circle it while it is being made. */
public class TileFocalManipulatorRenderer implements BlockEntityRenderer<TileFocalManipulator, TileFocalManipulatorRenderer.State> {
    /** Vertices of a ray beside its tip. */
    private static final float[][] RIM = {{-0.8F, -0.5F}, {0.8F, -0.5F}, {0.0F, 1.0F}};

    private final ItemModelResolver itemModels;

    public TileFocalManipulatorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState focus = new ItemStackRenderState();
        final List<ItemStackRenderState> crystals = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        float ticks;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileFocalManipulator tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.ticks = tile.getLevel().getGameTime() % 360_000L + partialTicks;
        this.itemModels.updateForTopItem(state.focus, tile.getTheItem(), ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
        state.crystals.clear();
        state.colors.clear();
        for (Aspect aspect : tile.crystals.getAspects()) {
            ItemStackRenderState crystal = new ItemStackRenderState();
            this.itemModels.updateForTopItem(crystal, TileFocalManipulator.crystal(tile.crystals, aspect), ItemDisplayContext.GROUND,
                    tile.getLevel(), null, 0);
            state.crystals.add(crystal);
            state.colors.add(aspect.getColor());
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float ticks = state.ticks;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.8F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(ticks % 360.0F));
        item(state.focus, Mth.sin(ticks / 14.0F) * 0.2F + 0.2F, state.lightCoords, poseStack, collector);
        poseStack.popPose();

        int count = state.crystals.size();
        for (int i = 0; i < count; i++) {
            float angle = ticks % 720.0F / 2.0F + 360 / count * i;
            float bob = Mth.sin((ticks + i * 10) / 12.0F) * 0.02F + 0.02F;
            int color = state.colors.get(i);

            poseStack.pushPose();
            poseStack.translate(0.5F, 1.3F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            poseStack.translate(0.0F, bob, 0.4F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-angle));
            poseStack.mulPose(camera.orientation);
            collector.submitCustomGeometry(poseStack, RenderWisp.PARTICLES,
                    (pose, buffer) -> RenderWisp.cell(pose, buffer, 64, 320 + (int) ticks % 16, 0.175F, ARGB.color(168, color)));
            poseStack.popPose();

            poseStack.pushPose();
            poseStack.translate(0.5F, 1.05F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            poseStack.translate(0.0F, bob, 0.4F);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            ray(angle, i, bob, color, ticks, poseStack, collector);
            ray(angle, (i + 1) * 5, bob, color, ticks, poseStack, collector);
            item(state.crystals.get(i), 0.0F, state.lightCoords, poseStack, collector);
            poseStack.popPose();
        }
    }

    /** As a dropped item that has just appeared, with {@code start} for where it is in its bobbing. */
    private static void item(ItemStackRenderState item, float start, int light, PoseStack poseStack, SubmitNodeCollector collector) {
        if (item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, Mth.sin(start) * 0.1F + 0.1F + 0.0625F - (float) item.getModelBoundingBox().minY, 0.0F);
        poseStack.mulPose(Axis.YP.rotation(start));
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private static void ray(float angle, int num, float lift, int color, float ticks, PoseStack poseStack, SubmitNodeCollector collector) {
        Random random = new Random(187L + num * num);
        float pan = Mth.sin((ticks + num * 10) / 15.0F) * 15.0F;
        float aperture = Mth.sin((ticks + num * 10) / 14.0F) * 2.0F;
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.475F + lift, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(pan));
        float length = (random.nextFloat() * 20.0F + 10.0F) / 30.0F;
        float width = (random.nextFloat() * 4.0F + 6.0F + aperture) / 30.0F;
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.dragonRays(), (pose, buffer) -> {
            for (int side = 0; side < RIM.length; side++) {
                buffer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(ARGB.color(168, color));
                rim(pose, buffer, RIM[side], length, width, color);
                rim(pose, buffer, RIM[(side + 1) % RIM.length], length, width, color);
            }
        });
        poseStack.popPose();
    }

    private static void rim(PoseStack.Pose pose, VertexConsumer buffer, float[] at, float length, float width, int color) {
        buffer.addVertex(pose, at[0] * width, length, at[1] * width).setColor(ARGB.color(0, color));
    }

    @Override
    public AABB getRenderBoundingBox(TileFocalManipulator tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }
}
