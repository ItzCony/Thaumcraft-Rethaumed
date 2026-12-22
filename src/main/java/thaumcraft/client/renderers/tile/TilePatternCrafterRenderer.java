package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.crafting.BlockPatternCrafter;
import thaumcraft.common.tiles.crafting.TilePatternCrafter;

/** Port of 1.12.2 TilePatternCrafterRenderer: the chosen pattern and two gears. */
public class TilePatternCrafterRenderer implements BlockEntityRenderer<TilePatternCrafter, TilePatternCrafterRenderer.State> {
    private static final RenderType TYPE_PATTERN = RenderTypes.entityTranslucent(texture("block/pattern_crafter_modes"));
    private static final RenderType TYPE_GEAR = RenderTypes.entityCutout(texture("misc/gear_brass"));
    private static final int PATTERNS = 10;
    /** Pixels of the gear texture. */
    private static final int PIXELS = 16;
    private static final float THICKNESS = 0.1F;

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        int type;
        float rotation;
    }

    public TilePatternCrafterRenderer(BlockEntityRendererProvider.Context context) {}

    private static Identifier texture(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/" + path + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TilePatternCrafter tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockPatternCrafter.FACING);
        state.type = tile.type;
        state.rotation = tile.rot % 360.0F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.75F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        poseStack.translate(0.0F, 0.0F, -0.501F); // 1.12 drew it exactly on the front, which flickers now
        poseStack.scale(0.5F, 0.5F, 0.5F);
        collector.submitCustomGeometry(poseStack, TYPE_PATTERN, (pose, buffer) -> QuadCentered.draw(pose, buffer, PATTERNS, state.type,
                vertex -> vertex.setColor(-1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0.0F, 0.0F, -1.0F)));
        poseStack.popPose();

        this.gear(state, poseStack, collector, -0.2F, -state.rotation);
        this.gear(state, poseStack, collector, 0.2F, state.rotation);
        poseStack.popPose();
    }

    private void gear(State state, PoseStack poseStack, SubmitNodeCollector collector, float x, float rotation) {
        poseStack.pushPose();
        poseStack.translate(x, -0.40625F, 0.05F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
        poseStack.scale(0.5F, 0.5F, 1.0F);
        poseStack.translate(-0.5F, -0.5F, 0.0F);
        collector.submitCustomGeometry(poseStack, TYPE_GEAR, (pose, buffer) -> extrude(pose, buffer, state.lightCoords, PIXELS, PIXELS, THICKNESS));
        poseStack.popPose();
    }

    /** 1.12 UtilsFX.renderTextureIn3D: the texture as a slab of size 1, with an edge at each of its pixels. */
    public static void extrude(PoseStack.Pose pose, VertexConsumer buffer, int light, int width, int height, float thickness) {
        float t = -thickness;
        quad(pose, buffer, light, 0, 0, 1, new float[][] {{0, 0, 0, 1, 1}, {1, 0, 0, 0, 1}, {1, 1, 0, 0, 0}, {0, 1, 0, 1, 0}});
        quad(pose, buffer, light, 0, 0, -1, new float[][] {{0, 1, t, 1, 0}, {1, 1, t, 0, 0}, {1, 0, t, 0, 1}, {0, 0, t, 1, 1}});
        for (int i = 0; i < width; i++) {
            float a = i / (float) width;
            float b = a + 1.0F / width;
            float u = 1.0F - a - 0.5F / width;
            quad(pose, buffer, light, -1, 0, 0, new float[][] {{a, 0, t, u, 1}, {a, 0, 0, u, 1}, {a, 1, 0, u, 0}, {a, 1, t, u, 0}});
            quad(pose, buffer, light, 1, 0, 0, new float[][] {{b, 1, t, u, 0}, {b, 1, 0, u, 0}, {b, 0, 0, u, 1}, {b, 0, t, u, 1}});
        }
        for (int i = 0; i < height; i++) {
            float a = i / (float) height;
            float b = a + 1.0F / height;
            float v = 1.0F - a - 0.5F / height;
            quad(pose, buffer, light, 0, 1, 0, new float[][] {{0, b, 0, 1, v}, {1, b, 0, 0, v}, {1, b, t, 0, v}, {0, b, t, 1, v}});
            quad(pose, buffer, light, 0, -1, 0, new float[][] {{1, a, 0, 0, v}, {0, a, 0, 1, v}, {0, a, t, 1, v}, {1, a, t, 0, v}});
        }
    }

    /** @param at x, y, z, u and v of each corner */
    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, float nx, float ny, float nz, float[][] at) {
        for (float[] v : at) {
            buffer.addVertex(pose, v[0], v[1], v[2]).setColor(-1).setUv(v[3], v[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}
