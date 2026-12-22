package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

import thaumcraft.common.lib.crafting.DustTriggerMultiblock;

/** Port of 1.12.2 GuiResearchPage.renderBluePrint: a structure in the Thaumonomicon, seen from any side. */
public final class StructureRenderer extends PictureInPictureRenderer<StructureRenderer.State> {
    /** Half the diagonal of the 3x3x3 altar, the largest structure a block of size 1 has to leave room for. */
    private static final float HALF_DIAGONAL = 2.6F;

    /** @param x y z of the middle of the block, from the middle of the structure */
    public record Block(ItemStackRenderState model, float x, float y, float z) {}

    public record State(List<Block> blocks, float rotX, float rotY, int x0, int y0, int x1, int y1, float scale,
            @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {}

    public StructureRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    /**
     * @param scale  pixels per block
     * @param layers how many layers to show, from the bottom
     */
    static void draw(GuiGraphicsExtractor g, DustTriggerMultiblock structure, int x, int y, float scale, int layers, float rotX, float rotY) {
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
                    ItemStackRenderState model = new ItemStackRenderState();
                    mc.getItemModelResolver().updateForTopItem(model, new ItemStack(layer[px][pz].source().get()), ItemDisplayContext.NONE, mc.level, null, 0);
                    blocks.add(new Block(model, px - (layer.length - 1) / 2.0F, up - (parts.length - 1) / 2.0F, pz - (layer[px].length - 1) / 2.0F));
                }
            }
        }
        int half = (int) Math.ceil(HALF_DIAGONAL * scale);
        ScreenRectangle scissor = g.peekScissorStack();
        g.submitPictureInPictureRenderState(new State(blocks, rotX, rotY, x - half, y - half, x + half, y + half, scale, scissor,
                PictureInPictureRenderState.getBounds(x - half, y - half, x + half, y + half, scissor)));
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
            block.model.submit(pose, dispatcher.getSubmitNodeStorage(), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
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
