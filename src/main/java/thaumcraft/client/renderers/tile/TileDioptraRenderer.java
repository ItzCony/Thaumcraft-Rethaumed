package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.blocks.devices.BlockDioptra;
import thaumcraft.common.tiles.devices.TileDioptra;

/** Port of 1.12.2 TileDioptraRenderer: a landscape of light over the dioptra, as high as there is aura. */
public class TileDioptraRenderer implements BlockEntityRenderer<TileDioptra, TileDioptraRenderer.State> {
    /** The surface only shows from its outer side. */
    public static final RenderPipeline GRID = ParticleEngine.LIT_ADDITIVE.toBuilder().withLocation(id("pipeline/dioptra_grid")).withCull(true).build();
    private static final RenderType TYPE_GRID = type("thaumcraft_dioptra_grid", GRID, "textures/misc/gridblock.png");
    private static final RenderType TYPE_SIDE = type("thaumcraft_dioptra_side", ParticleEngine.LIT_ADDITIVE, "textures/models/dioptra_side.png");
    private static final int CELLS = TileDioptra.SIZE - 1;
    private static final int SIDE_LIGHT = 220;
    private static final float[] SURFACE = {0.9F, 0.9F, 0.9F, 0.9F};
    /** The walls around it fade out towards the ground. */
    private static final float[] WALL_X = {0.0F, 0.9F, 0.9F, 0.0F};
    private static final float[] WALL_Z = {0.0F, 0.0F, 0.9F, 0.9F};
    private static final float[][] UV = {{0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}, {0.0F, 0.0F}};

    public static class State extends BlockEntityRenderState {
        final float[] heights = new float[TileDioptra.SIZE * TileDioptra.SIZE];
        float time;
        float red;
        float green;
        float blue;
    }

    public TileDioptraRenderer(BlockEntityRendererProvider.Context context) {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static RenderType type(String name, RenderPipeline pipeline, String texture) {
        return RenderType.create(name, RenderSetup.builder(pipeline).withTexture("Sampler0", id(texture)).useLightmap().createRenderSetup());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileDioptra tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        for (int i = 0; i < state.heights.length; i++) {
            state.heights[i] = tile.getGrid()[i] / 96.0F;
        }
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        float time = viewer == null ? 0.0F : viewer.tickCount + partialTicks;
        state.time = time;
        state.red = Mth.sin(time / 12.0F) * 0.05F + 0.85F;
        state.green = Mth.sin(time / 11.0F) * 0.05F + (tile.getBlockState().getValue(BlockDioptra.ENABLED) ? 0.9F : 0.45F);
        state.blue = Mth.sin(time / 10.0F) * 0.05F + 0.95F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.005F, 1.001F, 0.005F);
        poseStack.scale(0.99F, 1.0F, 0.99F);
        collector.submitCustomGeometry(poseStack, TYPE_GRID, (pose, buffer) -> grid(pose, buffer, state));
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(270.0F));
        for (int side = 0; side < 4; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F * side));
            poseStack.translate(0.0F, 0.0F, -0.5F);
            collector.submitCustomGeometry(poseStack, TYPE_SIDE, (pose, buffer) -> side(pose, buffer, state));
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static float height(State state, int x, int z) {
        return state.heights[x + z * TileDioptra.SIZE];
    }

    private static void grid(PoseStack.Pose pose, VertexConsumer buffer, State state) {
        int color = ARGB.colorFromFloat(1.0F, state.red * 0.8F, Mth.clamp(state.green, 0.0F, 1.0F), Mth.clamp(state.blue, 0.0F, 1.0F));
        for (int a = 0; a < CELLS; a++) {
            for (int b = 0; b < CELLS; b++) {
                // 1.12 reset the clock of the wave every tick, so it stood still
                double distance = Math.sqrt((a - 6) * (a - 6) + (b - 6) * (b - 6));
                int light = (int) (200.0F + Mth.sin((float) ((state.time - distance * 10.0) / 8.0)) * 15.0F);
                float x0 = a / (float) CELLS;
                float x1 = (a + 1) / (float) CELLS;
                float z0 = b / (float) CELLS;
                float z1 = (b + 1) / (float) CELLS;
                float h00 = height(state, a, b);
                float h10 = height(state, a + 1, b);
                float h11 = height(state, a + 1, b + 1);
                float h01 = height(state, a, b + 1);
                quad(pose, buffer, new float[][] {{x0, h00, z0}, {x1, h10, z0}, {x1, h11, z1}, {x0, h01, z1}}, true, SURFACE, color, light);
                if (a == 0) {
                    quad(pose, buffer, new float[][] {{0, 0, z0}, {0, h00, z0}, {0, h01, z1}, {0, 0, z1}}, true, WALL_X, color, light);
                }
                if (a == CELLS - 1) {
                    quad(pose, buffer, new float[][] {{1, 0, z0}, {1, h10, z0}, {1, h11, z1}, {1, 0, z1}}, false, WALL_X, color, light);
                }
                if (b == 0) {
                    quad(pose, buffer, new float[][] {{x0, 0, 0}, {x1, 0, 0}, {x1, h10, 0}, {x0, h00, 0}}, true, WALL_Z, color, light);
                }
                if (b == CELLS - 1) {
                    quad(pose, buffer, new float[][] {{x0, 0, 1}, {x1, 0, 1}, {x1, h11, 1}, {x0, h01, 1}}, false, WALL_Z, color, light);
                }
            }
        }
    }

    /** @param flip draw it from the other side */
    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float[][] at, boolean flip, float[] alpha, int color, int light) {
        for (int i = 0; i < 4; i++) {
            int corner = flip ? 3 - i : i;
            buffer.addVertex(pose, at[corner][0], at[corner][1], at[corner][2]).setUv(UV[corner][0], UV[corner][1])
                    .setColor(ARGB.color(alpha[corner], color)).setLight(light);
        }
    }

    private static void side(PoseStack.Pose pose, VertexConsumer buffer, State state) {
        int color = ARGB.colorFromFloat(0.8F, state.red, Mth.clamp(state.green, 0.0F, 1.0F), Mth.clamp(state.blue, 0.0F, 1.0F));
        QuadCentered.draw(pose, buffer, 1, 0, vertex -> vertex.setColor(color).setLight(SIDE_LIGHT));
    }

    @Override
    public AABB getRenderBoundingBox(TileDioptra tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }
}
