package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.lib.EnderShader;
import thaumcraft.common.tiles.misc.TileHole;

/** Port of 1.12.2 TileHoleRenderer: a field of stars on the walls of the hole. */
public class TileHoleRenderer implements BlockEntityRenderer<TileHole, TileHoleRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final List<Direction> walls = new ArrayList<>();
    }

    public TileHoleRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileHole tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.walls.clear();
        for (Direction side : Direction.values()) {
            if (tile.getLevel().getBlockState(tile.getBlockPos().relative(side)).isSolidRender()) {
                state.walls.add(side);
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.walls.isEmpty()) {
            List<Direction> walls = List.copyOf(state.walls);
            collector.submitCustomGeometry(poseStack, EnderShader.TYPE_SOLID,
                    (pose, buffer) -> walls.forEach(side -> EnderShader.window(pose, buffer, side, 0.5F, 0.499F, 0.5F, 0.5F)));
        }
    }
}
