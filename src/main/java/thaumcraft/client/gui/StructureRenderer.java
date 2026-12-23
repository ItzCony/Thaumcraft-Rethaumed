package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.Nullable;

import thaumcraft.common.lib.crafting.DustTriggerMultiblock;

/** Port of 1.12.2 GuiResearchPage.renderBluePrint: a structure in the Thaumonomicon, seen from any side. */
public final class StructureRenderer extends PictureInPictureRenderer<StructureRenderer.State> {
    /** Half the diagonal of the 3x3x3 altar, the largest structure a block of size 1 has to leave room for. */
    private static final float HALF_DIAGONAL = 2.6F;
    private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();

    /** @param x y z of the middle of the block, from the middle of the structure */
    public record Block(Model model, float x, float y, float z) {}

    @FunctionalInterface
    public interface Model {
        /** With the middle of the block at the origin. */
        void submit(PoseStack pose, SubmitNodeCollector collector);
    }

    public record State(List<Block> blocks, float rotX, float rotY, int x0, int y0, int x1, int y1, float scale,
            @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {}

    public StructureRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    /**
     * @param scale  pixels per block
     * @param layers how many layers to show, from the bottom
     */
    public static void draw(GuiGraphicsExtractor g, DustTriggerMultiblock structure, int x, int y, float scale, int layers, float rotX, float rotY) {
        x += Math.round(g.pose().m20()); // pictures in pictures do not follow the pose
        y += Math.round(g.pose().m21());
        DustTriggerMultiblock.Part[][][] parts = structure.blueprint();
        Minecraft mc = Minecraft.getInstance();
        List<Block> blocks = new ArrayList<>();
        for (int up = 0; up < Math.min(parts.length, layers); up++) {
            DustTriggerMultiblock.Part[][] layer = parts[parts.length - 1 - up];
            for (int px = 0; px < layer.length; px++) {
                for (int pz = 0; pz < layer[px].length; pz++) {
                    if (layer[px][pz] == null) {
                        continue;
                    }
                    blocks.add(new Block(model(mc, layer, px, pz), px - (layer.length - 1) / 2.0F, up - (parts.length - 1) / 2.0F, pz - (layer[px].length - 1) / 2.0F));
                }
            }
        }
        int half = (int) Math.ceil(HALF_DIAGONAL * scale);
        ScreenRectangle scissor = g.peekScissorStack();
        g.submitPictureInPictureRenderState(new State(blocks, rotX, rotY, x - half, y - half, x + half, y + half, scale, scissor,
                PictureInPictureRenderState.getBounds(x - half, y - half, x + half, y + half, scissor)));
    }

    private static Model model(Minecraft mc, DustTriggerMultiblock.Part[][] layer, int x, int z) {
        BlockState state = layer[x][z].shown().get();
        if (!state.getFluidState().isEmpty()) {
            TextureAtlasSprite sprite = mc.getModelManager().getFluidStateModelSet().get(state.getFluidState()).stillMaterial().sprite();
            float height = state.getFluidState().getOwnHeight();
            return (pose, collector) -> collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS),
                    (last, buffer) -> fluid(last, buffer, sprite, height));
        }
        if (state.getRenderShape() == RenderShape.MODEL) { // the items of bars and cauldrons are flat
            if (state.getBlock() instanceof CrossCollisionBlock) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), isSolid(layer, x + side.getStepX(), z + side.getStepZ()));
                }
            }
            BlockModelRenderState model = new BlockModelRenderState();
            mc.getBlockModelResolver().update(model, state, BLOCK_CONTEXT);
            return (pose, collector) -> {
                pose.translate(-0.5F, -0.5F, -0.5F);
                model.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            };
        }
        ItemStackRenderState model = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(model, new ItemStack(state.getBlock()), ItemDisplayContext.NONE, mc.level, null, 0);
        return (pose, collector) -> model.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    private static boolean isSolid(DustTriggerMultiblock.Part[][] layer, int x, int z) {
        return x >= 0 && x < layer.length && z >= 0 && z < layer[x].length && layer[x][z] != null
                && layer[x][z].shown().get().isSolidRender();
    }

    /** The top and the sides. */
    private static void fluid(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, float height) {
        float top = height - 0.5F;
        vertex(pose, buffer, sprite, Direction.UP, -0.5F, top, -0.5F, 0.0F, 0.0F);
        vertex(pose, buffer, sprite, Direction.UP, -0.5F, top, 0.5F, 0.0F, 1.0F);
        vertex(pose, buffer, sprite, Direction.UP, 0.5F, top, 0.5F, 1.0F, 1.0F);
        vertex(pose, buffer, sprite, Direction.UP, 0.5F, top, -0.5F, 1.0F, 0.0F);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            float x = side.getStepX() * 0.5F;
            float z = side.getStepZ() * 0.5F;
            // half a side to the left, as seen from outside
            float lx = side.getClockWise().getStepX() * 0.5F;
            float lz = side.getClockWise().getStepZ() * 0.5F;
            vertex(pose, buffer, sprite, side, x + lx, top, z + lz, 0.0F, 1.0F - height);
            vertex(pose, buffer, sprite, side, x + lx, -0.5F, z + lz, 0.0F, 1.0F);
            vertex(pose, buffer, sprite, side, x - lx, -0.5F, z - lz, 1.0F, 1.0F);
            vertex(pose, buffer, sprite, side, x - lx, top, z - lz, 1.0F, 1.0F - height);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, Direction side, float x, float y, float z,
            float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(sprite.getU(u), sprite.getV(v)).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        pose.scale(1.0F, -1.0F, -1.0F);
        pose.mulPose(Axis.XP.rotationDegrees(state.rotX));
        pose.mulPose(Axis.YP.rotationDegrees(state.rotY));
        var renderer = Minecraft.getInstance().gameRenderer;
        renderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        var dispatcher = renderer.getFeatureRenderDispatcher();
        for (Block block : state.blocks) {
            pose.pushPose();
            pose.translate(block.x, block.y, block.z);
            block.model.submit(pose, dispatcher.getSubmitNodeStorage());
            pose.popPose();
        }
        dispatcher.renderAllFeatures();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "thaumcraft structure";
    }
}
