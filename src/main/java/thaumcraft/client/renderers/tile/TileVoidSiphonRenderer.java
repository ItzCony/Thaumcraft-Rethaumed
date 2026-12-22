package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.lib.EnderShader;
import thaumcraft.common.tiles.crafting.TileVoidSiphon;

/** Port of 1.12.2 TileVoidSiphonRenderer: stars in the orb and in the windows of the foot while it works. */
public class TileVoidSiphonRenderer implements BlockEntityRenderer<TileVoidSiphon, TileVoidSiphonRenderer.State> {
    public static class State extends BlockEntityRenderState {
        boolean enabled;
    }

    public TileVoidSiphonRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileVoidSiphon tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.enabled = tile.isEnabled();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.enabled) {
            return;
        }
        collector.submitCustomGeometry(poseStack, EnderShader.TYPE_ADDITIVE, (pose, buffer) -> windows(pose, buffer, 0.875F, 0.126F, 0.1F, 0.1F));
        collector.submitCustomGeometry(poseStack, EnderShader.TYPE_SOLID, (pose, buffer) -> windows(pose, buffer, 0.3125F, 0.26F, 0.125F, 0.25F));
    }

    /** A rectangle on each side of a cube around a point at height {@code y}. */
    private static void windows(PoseStack.Pose pose, VertexConsumer buffer, float y, float distance, float halfWidth, float halfHeight) {
        for (Direction face : Direction.values()) {
            Vector3f wide = (face.getAxis() == Direction.Axis.X ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(1.0F, 0.0F, 0.0F)).mul(halfWidth);
            Vector3f high = (face.getAxis() == Direction.Axis.Y ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(0.0F, 1.0F, 0.0F)).mul(halfHeight);
            Vector3f centre = face.step().mul(distance).add(0.5F, y, 0.5F);
            for (int[] corner : new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                Vector3f at = new Vector3f(centre).add(new Vector3f(wide).mul(corner[0])).add(new Vector3f(high).mul(corner[1]));
                EnderShader.vertex(buffer, pose.pose().transformPosition(at));
            }
        }
    }
}
