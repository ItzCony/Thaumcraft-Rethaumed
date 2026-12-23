package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.ObjModel;
import thaumcraft.common.blocks.crafting.BlockGolemBuilder;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;

/** Port of 1.12.2 TileGolemBuilderRenderer: all of the golem press, with lava in its cauldron. */
public class TileGolemBuilderRenderer implements BlockEntityRenderer<TileGolemBuilder, TileGolemBuilderRenderer.State> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "models/obj/golem_builder.obj");
    private static final RenderType TYPE = RenderTypes.entityCutout(
            Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/block/golembuilder.png"));
    private static final RenderType LAVA = RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);
    private static final String PRESS = "press";
    private static final int LAVA_LIGHT = 200;
    private static final float LAVA_SIZE = 0.625F;

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float press;
    }

    public TileGolemBuilderRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileGolemBuilder tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockGolemBuilder.FACING);
        state.press = Mth.sin(tile.press * Mth.DEG_TO_RAD) * 0.625F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(switch (state.facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> 270.0F;
            default -> 0.0F;
        }));
        collector.submitCustomGeometry(poseStack, TYPE, (pose, buffer) -> model(state, pose, buffer));
        ModelFeatureRenderer.CrumblingOverlay cracks = state.breakProgress;
        if (cracks != null) {
            collector.order(1).submitCustomGeometry(poseStack, ModelBakery.DESTROY_TYPES.get(cracks.progress()),
                    (pose, buffer) -> model(state, pose, new SheetedDecalTextureGenerator(buffer, cracks.cameraPose(), 1.0F)));
        }
        TextureAtlasSprite lava = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(Fluids.LAVA.defaultFluidState())
                .stillMaterial().sprite();
        collector.submitCustomGeometry(poseStack, LAVA, (pose, buffer) -> {
            float x = LAVA_SIZE / 2.0F;
            float near = 1.0F - x;
            float far = 1.0F + x;
            lava(pose, buffer, -x, far, lava.getU1(), lava.getV1());
            lava(pose, buffer, x, far, lava.getU0(), lava.getV1());
            lava(pose, buffer, x, near, lava.getU0(), lava.getV0());
            lava(pose, buffer, -x, near, lava.getU1(), lava.getV0());
        });
        poseStack.popPose();
    }

    private static void model(State state, PoseStack.Pose pose, VertexConsumer buffer) {
        ObjModel model = ObjModel.get(MODEL);
        for (String part : model.partNames()) {
            if (!part.equals(PRESS)) {
                model.render(part, pose, buffer, state.lightCoords, OverlayTexture.NO_OVERLAY, -1);
            }
        }
        PoseStack.Pose lowered = pose.copy();
        lowered.translate(0.0F, -state.press, 0.0F);
        model.render(PRESS, lowered, buffer, state.lightCoords, OverlayTexture.NO_OVERLAY, -1);
    }

    private static void lava(PoseStack.Pose pose, VertexConsumer buffer, float x, float z, float u, float v) {
        buffer.addVertex(pose, x, LAVA_SIZE, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LAVA_LIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public AABB getRenderBoundingBox(TileGolemBuilder tile) {
        return new AABB(tile.getBlockPos()).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 1.0, 0.0);
    }
}
