package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.essentia.TileEssentiaStorage;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.init.ModConfig;

/** Port of 1.12.2 TileJarRenderer and TileAlembicRenderer: the label, for a jar the contents, the brace and
 * the neck under a tube, and for an alembic the nozzles into tubes.
 */
public class TileEssentiaStorageRenderer<T extends TileEssentiaStorage>
        implements BlockEntityRenderer<T, TileEssentiaStorageRenderer.State> {
    private static final Identifier TEX_LABEL = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/label.png");
    private static final Identifier TEX_BRINE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/jarbrine.png");
    /** 1.12 RenderCubes brightness 200. */
    private static final int CONTENTS_LIGHT = LightCoordsUtil.pack(12, 0);

    private final TextureAtlasSprite glow;
    private final ModelPart brace;
    private final ModelPart neck;
    private final NozzleModel nozzle = new NozzleModel();

    public static class State extends BlockEntityRenderState {
        boolean jar;
        boolean blocked;
        /** A jar with a tube on top. */
        boolean connected;
        /** Sides on which an alembic fills a tube. */
        final List<Direction> nozzles = new ArrayList<>();
        /** Height of the contents in blocks, 0 when empty. */
        float level;
        int color;
        @Nullable Aspect label;
        Direction facing = Direction.NORTH;
        /** Jar labels hang a little crooked. */
        float roll;
    }

    public TileEssentiaStorageRenderer(BlockEntityRendererProvider.Context context) {
        this.glow = context.sprites().get(Sheets.BLOCKS_MAPPER.apply(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "animatedglow")));
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("lid", CubeListBuilder.create().texOffs(32, 24).addBox(-3.0F, 12.0F, -3.0F, 6.0F, 2.0F, 6.0F), PartPose.ZERO);
        this.brace = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 23).addBox(-2.0F, -16.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.ZERO);
        this.neck = LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.label = tile.aspectFilter;
        state.facing = tile.facing;
        state.jar = tile instanceof TileJarFillable;
        state.blocked = tile instanceof TileJarFillable jar && jar.blocked;
        state.connected = state.jar && IEssentiaTransport.connectable(tile.getLevel(), tile.getBlockPos(), Direction.UP) != null;
        state.nozzles.clear();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!state.jar && tile.canOutputTo(dir)) {
                IEssentiaTransport tube = IEssentiaTransport.connectable(tile.getLevel(), tile.getBlockPos(), dir);
                if (tube != null && tube.canInputFrom(dir.getOpposite())) {
                    state.nozzles.add(dir);
                }
            }
        }
        state.level = state.jar && tile.aspect != null ? 0.625F * tile.amount / tile.capacity : 0.0F;
        state.color = tile.aspect == null ? -1 : ARGB.opaque(tile.aspect.getColor());
        state.roll = state.jar && state.label != null && ModConfig.CROOKED.get()
                ? (state.label.getTag().hashCode() + tile.getBlockPos().getX() + state.facing.get3DDataValue()) % 4 - 2 : 0.0F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Direction dir : state.nozzles) {
            this.nozzle.submit(poseStack, collector, dir, state.lightCoords);
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, state.jar ? 0.01F : 0.0F, 0.5F);
        if (state.level > 0.0F) {
            collector.submitCustomGeometry(poseStack, Sheets.cutoutBlockSheet(), (pose, buffer) -> this.contents(pose, buffer, state));
        }

        if (state.blocked) {
            collector.submitModelPart(this.brace, poseStack, RenderTypes.entityCutout(TEX_BRINE), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        }

        if (state.connected) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.scale(0.9F, 1.0F, 0.9F);
            collector.submitModelPart(this.neck, poseStack, RenderTypes.entityCutout(TEX_BRINE), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            poseStack.popPose();
        }
        if (state.label != null) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
            poseStack.translate(0.0F, state.jar ? 0.4F : 0.5F, state.jar ? 0.315F : 0.376F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(state.roll));
            this.label(collector, poseStack, RenderTypes.entityCutout(TEX_LABEL), state.jar ? 0.25F : 0.22F, -1, state.lightCoords);
            poseStack.translate(0.0F, 0.0F, 0.001F);
            this.label(collector, poseStack, RenderTypes.entityTranslucent(state.label.getImage()), state.jar ? 0.168F : 0.16F,
                    ARGB.opaque(state.label.getColor()), state.lightCoords);
        }

        poseStack.popPose();
    }

    private void label(SubmitNodeCollector collector, PoseStack poseStack, RenderType type, float half, int color, int light) {
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            vertex(pose, buffer, -half, half, 0.0F, 0.0F, 0.0F, color, light, Direction.SOUTH);
            vertex(pose, buffer, -half, -half, 0.0F, 0.0F, 1.0F, color, light, Direction.SOUTH);
            vertex(pose, buffer, half, -half, 0.0F, 1.0F, 1.0F, color, light, Direction.SOUTH);
            vertex(pose, buffer, half, half, 0.0F, 1.0F, 0.0F, color, light, Direction.SOUTH);
        });
    }

    /** A box from 4/16 to 12/16, standing on the bottom of the jar. */
    private void contents(PoseStack.Pose pose, VertexConsumer buffer, State state) {
        float y0 = 0.0625F;
        float y1 = y0 + state.level;
        float u0 = this.glow.getU(0.25F);
        float u1 = this.glow.getU(0.75F);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            // corner of the box to the left and to the right of someone looking at this side
            Direction right = side.getCounterClockWise();
            float x = side.getStepX() * 0.25F;
            float z = side.getStepZ() * 0.25F;
            float dx = right.getStepX() * 0.25F;
            float dz = right.getStepZ() * 0.25F;
            float v0 = this.glow.getV(1.0F - y1);
            float v1 = this.glow.getV(1.0F - y0);
            vertex(pose, buffer, x - dx, y1, z - dz, u0, v0, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, x - dx, y0, z - dz, u0, v1, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, x + dx, y0, z + dz, u1, v1, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, x + dx, y1, z + dz, u1, v0, state.color, CONTENTS_LIGHT, side);
        }

        float v0 = this.glow.getV(0.25F);
        float v1 = this.glow.getV(0.75F);
        for (Direction side : Direction.Plane.VERTICAL) {
            float y = side == Direction.UP ? y1 : y0;
            float z = side == Direction.UP ? 0.25F : -0.25F;
            vertex(pose, buffer, -0.25F, y, -z, u0, v0, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, -0.25F, y, z, u0, v1, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, 0.25F, y, z, u1, v1, state.color, CONTENTS_LIGHT, side);
            vertex(pose, buffer, 0.25F, y, -z, u1, v0, state.color, CONTENTS_LIGHT, side);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int color,
            int light, Direction normal) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
    }
}
