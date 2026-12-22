package thaumcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.essentia.BlockTube;
import thaumcraft.common.items.casters.ItemCaster;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.tiles.essentia.TileTube;

/** Port of 1.12.2 BlockTube.getSelectedBoundingBox: one box around a tube, or the part that a caster or resonator would use. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
final class TubeOutline {
    private TubeOutline() {}

    @SubscribeEvent
    static void onOutline(ExtractBlockOutlineRenderStateEvent event) {
        if (!(event.getBlockState().getBlock() instanceof BlockTube)) {
            return;
        }
        AABB box = BlockTube.box(event.getBlockState());
        Player player = Minecraft.getInstance().player;
        if (player != null && (isTool(player.getMainHandItem()) || isTool(player.getOffhandItem()))
                && event.getLevel().getBlockEntity(event.getBlockPos()) instanceof TileTube tube) {
            int hit = tube.subHit(player);
            if (hit >= 0) {
                box = tube.part(hit);
            }
        }
        VoxelShape shape = Shapes.create(box);
        event.addCustomRenderer((state, buffer, poseStack, translucentPass, levelState) -> {
            if (state.isTranslucent() == translucentPass) {
                render(state, shape, buffer, poseStack, levelState);
            }
            return true;
        });
    }

    private static boolean isTool(ItemStack stack) {
        return stack.getItem() instanceof ItemCaster || stack.getItem() instanceof ItemResonator;
    }

    /** As LevelRenderer.renderBlockOutline. */
    private static void render(BlockOutlineRenderState state, VoxelShape shape, MultiBufferSource.BufferSource buffer, PoseStack poseStack,
            LevelRenderState levelState) {
        Vec3 camera = levelState.cameraRenderState.pos;
        BlockPos pos = state.pos();
        double x = pos.getX() - camera.x;
        double y = pos.getY() - camera.y;
        double z = pos.getZ() - camera.z;
        if (state.highContrast()) {
            ShapeRenderer.renderShape(poseStack, buffer.getBuffer(RenderTypes.secondaryBlockOutline()), shape, x, y, z, 0xFF000000, 7.0F);
        }
        ShapeRenderer.renderShape(poseStack, buffer.getBuffer(RenderTypes.lines()), shape, x, y, z,
                state.highContrast() ? 0xFF57FFE1 : ARGB.black(102),
                Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth);
        buffer.endLastBatch();
    }
}
