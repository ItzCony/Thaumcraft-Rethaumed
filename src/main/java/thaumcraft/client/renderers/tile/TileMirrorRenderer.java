package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.tiles.devices.TileMirror;
import thaumcraft.common.tiles.devices.TileMirrorBase;

/**
 * Port of 1.12.2 TileMirrorRenderer. Behind the glass of a linked mirror lie the 16 star fields of the old end portal,
 * each deeper than the next and fixed in the world, so they shift against each other as one walks by.
 */
public class TileMirrorRenderer implements BlockEntityRenderer<TileMirrorBase, TileMirrorRenderer.State> {
    private static final RenderPipeline TUNNEL = RenderPipelines.GUI_TEXTURED.toBuilder()
            .withLocation(id("pipeline/mirror_tunnel"))
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withCull(false)
            .build();
    private static final RenderPipeline FIELD = RenderPipelines.GUI_TEXTURED.toBuilder()
            .withLocation(id("pipeline/mirror_field"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();
    public static final List<RenderPipeline> PIPELINES = List.of(TUNNEL, FIELD);

    private static final RenderType TYPE_TUNNEL = RenderType.create("thaumcraft_mirror_tunnel",
            RenderSetup.builder(TUNNEL).withTexture("Sampler0", id("textures/misc/tunnel.png")).createRenderSetup());
    private static final RenderType TYPE_FIELD = RenderType.create("thaumcraft_mirror_field",
            RenderSetup.builder(FIELD).withTexture("Sampler0", id("textures/misc/particlefield.png")).createRenderSetup());
    private static final RenderType TYPE_PANE = RenderTypes.entityTranslucent(id("textures/block/mirrorpane.png"));
    private static final RenderType TYPE_PANE_OPEN = RenderTypes.entityTranslucent(id("textures/block/mirrorpanetrans.png"));

    private static final int LAYERS = 16;
    private static final int[] COLORS = colors();
    /** The frame is 3 pixels wide. */
    private static final float MARGIN = 0.1875F;
    /** Distance of the portal from the wall. */
    private static final float OFFSET = 0.01F;
    private static final double PORTAL_RANGE = 32.0;

    private final ItemModelResolver itemModels;
    private @Nullable ItemStack frame;
    private @Nullable ItemStack essentiaFrame;

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState frame = new ItemStackRenderState();
        Direction facing = Direction.UP;
        boolean linked;
    }

    public TileMirrorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static int[] colors() {
        Random random = new Random(31100L);
        int[] colors = new int[LAYERS];
        for (int i = 0; i < LAYERS; i++) {
            float red = random.nextFloat() * 0.5F + 0.1F;
            float green = random.nextFloat() * 0.5F + 0.4F;
            float blue = random.nextFloat() * 0.5F + 0.5F;
            float strength = i == 0 ? 0.1F : 1.0F / (LAYERS - i + 1.0F);
            colors[i] = i == 0 ? ARGB.colorFromFloat(1.0F, strength, strength, strength)
                    : ARGB.colorFromFloat(1.0F, red * strength, green * strength, blue * strength);
        }
        return colors;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileMirrorBase tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockMirror.FACING);
        state.linked = tile.linked;
        if (this.frame == null) {
            this.frame = frameItem("mirror_frame");
            this.essentiaFrame = frameItem("mirror_essentia_frame");
        }
        this.itemModels.updateForTopItem(state.frame, tile instanceof TileMirror ? this.frame : this.essentiaFrame, ItemDisplayContext.NONE,
                tile.getLevel(), null, 0);
    }

    private static ItemStack frameItem(String model) {
        ItemStack stack = new ItemStack(Items.FEATHER);
        stack.set(DataComponents.ITEM_MODEL, id(model));
        return stack;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean open = state.linked && camera.pos.closerThan(Vec3.atCenterOf(state.blockPos), PORTAL_RANGE);
        if (open) {
            collector.submitCustomGeometry(poseStack, TYPE_TUNNEL, (pose, buffer) -> layer(pose, buffer, state, camera.pos, 0));
            collector.order(1).submitCustomGeometry(poseStack, TYPE_FIELD, (pose, buffer) -> {
                for (int i = 1; i < LAYERS; i++) {
                    layer(pose, buffer, state, camera.pos, i);
                }
            });
        }
        poseStack.pushPose();
        // the wall becomes the plane z = 0, and the room lies towards -z
        poseStack.translate(0.5F, 0.5F, 0.5F);
        switch (state.facing) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case NORTH -> {}
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        }
        poseStack.translate(0.0F, 0.0F, 0.5F);

        poseStack.pushPose();
        // 1.12 drew the picture upside down
        poseStack.translate(0.0F, 0.0F, -OFFSET - 0.03125F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        state.frame.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();

        poseStack.translate(0.0F, 0.0F, -0.02F);
        collector.order(2).submitCustomGeometry(poseStack, open ? TYPE_PANE_OPEN : TYPE_PANE, (pose, buffer) -> {
            pane(pose, buffer, -0.5F, 0.5F, state.lightCoords);
            pane(pose, buffer, 0.5F, 0.5F, state.lightCoords);
            pane(pose, buffer, 0.5F, -0.5F, state.lightCoords);
            pane(pose, buffer, -0.5F, -0.5F, state.lightCoords);
        });
        poseStack.popPose();
    }

    /** Lit from above whatever way it faces: the quad of 1.12 was not shaded. */
    private static void pane(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, int light) {
        buffer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(0.5F - x, 0.5F - y).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    /**
     * One star field. 1.12 had OpenGL generate the texture coordinates; what it came to is the point where the line of
     * sight through each corner meets a plane {@code depth} blocks behind the mirror.
     */
    private static void layer(PoseStack.Pose pose, VertexConsumer buffer, State state, Vec3 camera, int i) {
        double depth = i == 0 ? 65.0 : LAYERS - i;
        double scale = i == 0 ? 0.125 : i == 1 ? 0.5 : 0.0625;
        double angle = Math.toRadians((i * i * 4321 + i * 9) * 2.0F);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double drift = System.currentTimeMillis() % 700000L / 250000.0;

        BlockPos pos = state.blockPos;
        Direction.Axis axis = state.facing.getAxis();
        double plane = state.facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? OFFSET : 1.0 - OFFSET;
        double distance = (camera.get(axis) - pos.get(axis) - plane) * state.facing.getAxisDirection().getStep();
        if (distance <= 0.0) {
            return;
        }
        Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        Direction.Axis up = axis == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        double wholeU = 0.0;
        double wholeV = 0.0;
        for (int corner = 0; corner < 4; corner++) {
            float a = corner < 2 ? MARGIN : 1.0F - MARGIN;
            float b = corner == 0 || corner == 3 ? MARGIN : 1.0F - MARGIN;
            double s = pos.get(across) + a;
            double t = pos.get(up) + b;
            s = -(s + (s - camera.get(across)) * depth / distance) - 0.5;
            t = -(t + (t - camera.get(up)) * depth / distance) - 0.5;
            double u = (s * cos - t * sin + 0.5) * scale;
            double v = (s * sin + t * cos + 0.5) * scale + drift;
            if (corner == 0) {
                // far from the origin a float would have no room left for the fraction
                wholeU = Math.floor(u);
                wholeV = Math.floor(v);
            }
            float x = axis == Direction.Axis.X ? (float) plane : a;
            float y = axis == Direction.Axis.Y ? (float) plane : b;
            float z = axis == Direction.Axis.Z ? (float) plane : axis == Direction.Axis.X ? a : b;
            buffer.addVertex(pose, x, y, z).setUv((float) (u - wholeU), (float) (v - wholeV)).setColor(COLORS[i]);
        }
    }
}
