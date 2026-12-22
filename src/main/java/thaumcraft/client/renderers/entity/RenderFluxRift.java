package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import thaumcraft.client.lib.EnderShader;
import thaumcraft.client.lib.PolyCone;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.lib.utils.EntityUtils;

/** Port of 1.12.2 RenderFluxRift: a swaying crack full of stars, in three glowing coats. Goggles show the innermost coat through walls. */
public class RenderFluxRift extends EntityRenderer<EntityFluxRift, RenderFluxRift.State> {
    private static final int GLOWS = 3;
    private static final int SIDES = 6;

    public static class State extends EntityRenderState {
        Vector3d[] points = {};
        double[] widths = {};
        boolean goggles;
    }

    public RenderFluxRift(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityFluxRift rift, State state, float partialTicks) {
        super.extractRenderState(rift, state, partialTicks);
        state.goggles = EntityUtils.hasGoggles(Minecraft.getInstance().player);
        int size = rift.points.size();
        state.points = new Vector3d[size];
        state.widths = new double[size];
        // the less stable, the more it sways
        double sway = Mth.clamp(1.0F - rift.getRiftStability() / 50.0F, 0.0F, 1.5F) * 0.1F;
        for (int i = 0; i < size; i++) {
            float time = rift.tickCount + partialTicks;
            if (i > size / 2) {
                time -= i * 10;
            } else if (i < size / 2) {
                time += i * 10;
            }
            Vec3 point = rift.points.get(i);
            state.points[i] = new Vector3d(
                    point.x + Math.sin(time / 50.0F) * sway, point.y + Math.sin(time / 60.0F) * sway, point.z + Math.sin(time / 70.0F) * sway);
            state.widths[i] = rift.widths.get(i) * (1.0 - Math.sin(time / 8.0F) * sway);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.points.length <= 2) {
            return;
        }
        if (state.goggles) {
            collector.submitCustomGeometry(poseStack, EnderShader.TYPE_THROUGH, (pose, buffer) -> tube(state, pose, buffer, 1.25F));
        }
        collector.submitCustomGeometry(poseStack, EnderShader.TYPE_ADDITIVE, (pose, buffer) -> {
            for (int glow = state.goggles ? 1 : 0; glow < GLOWS; glow++) {
                tube(state, pose, buffer, 1.25F + 0.5F * glow);
            }
        });
        collector.order(1).submitCustomGeometry(poseStack, EnderShader.TYPE_SOLID, (pose, buffer) -> tube(state, pose, buffer, 1.0F));
    }

    private static void tube(State state, PoseStack.Pose pose, VertexConsumer buffer, float scale) {
        double[] radii = new double[state.widths.length];
        for (int i = 0; i < radii.length; i++) {
            radii[i] = state.widths[i] * scale;
        }
        PolyCone.draw(state.points, radii, SIDES, new Vector3f(), 0.0F, 0.0F,
                (at, u, v, point) -> EnderShader.vertex(buffer, pose.pose().transformPosition(at, new Vector3f())));
    }
}
