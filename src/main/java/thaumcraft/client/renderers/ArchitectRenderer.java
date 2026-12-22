package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;
import thaumcraft.api.items.IArchitect;
import thaumcraft.client.fx.ParticleEngine;

/** Port of the 1.12.2 WandRenderingHandler overlay: a glowing frame around the blocks an {@link IArchitect} picks. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class ArchitectRenderer {
    private static final ContextKey<List<BlockPos>> BLOCKS = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "architect_blocks"));
    private static final RenderType SIDE = ParticleEngine.seeThroughAdditive("thaumcraft_frame_side", "textures/misc/frame_side.png");
    private static final RenderType CORNER = ParticleEngine.seeThroughAdditive("thaumcraft_frame_corner", "textures/misc/frame_corner.png");

    /** By side of the block: the corners of the cube that it has, as x + 2z + 4 for the lower ones. */
    private static final int[][] CORNERS = {{4, 5, 6, 7}, {0, 1, 2, 3}, {0, 1, 4, 5}, {2, 3, 6, 7}, {0, 2, 4, 6}, {1, 3, 5, 7}};
    private static final int[][] CORNER_ANGLES = {{0, 90, 270, 180}, {270, 180, 0, 90}, {180, 90, 270, 0}, {0, 270, 90, 180}, {270, 180, 0, 90}, {180, 270, 90, 0}};

    private static List<BlockPos> blocks() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return List.of();
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof IArchitect architect) {
                return architect.getArchitectBlocks(stack, mc.level, hit.getBlockPos(), hit.getDirection(), mc.player);
            }
        }
        return List.of();
    }

    @SubscribeEvent
    static void onOutline(ExtractBlockOutlineRenderStateEvent event) {
        if (!blocks().isEmpty()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        event.getRenderState().setRenderData(BLOCKS, blocks());
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        List<BlockPos> blocks = event.getLevelRenderState().getRenderDataOrDefault(BLOCKS, List.of());
        if (blocks.isEmpty()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        for (BlockPos pos : blocks) {
            Vec3 at = Vec3.atCenterOf(pos).subtract(event.getLevelRenderState().cameraRenderState.pos);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            event.getSubmitNodeCollector().submitCustomGeometry(pose, SIDE, (last, buffer) -> {
                for (Direction side : Direction.values()) {
                    if (!blocks.contains(pos.relative(side))) {
                        face(last, buffer, side, 0, 0.1F);
                    }
                }
            });
            event.getSubmitNodeCollector().submitCustomGeometry(pose, CORNER, (last, buffer) -> {
                for (Direction side : Direction.values()) {
                    for (int i = 0; i < 4 && !blocks.contains(pos.relative(side)); i++) {
                        if (isOuterCorner(blocks, pos, CORNERS[side.ordinal()][i])) {
                            face(last, buffer, side, CORNER_ANGLES[side.ordinal()][i], 0.66F);
                        }
                    }
                }
            });
            pose.popPose();
        }
    }

    /** Whether none of the three neighbours at a corner of the cube is outlined as well. */
    private static boolean isOuterCorner(List<BlockPos> blocks, BlockPos pos, int corner) {
        return !blocks.contains(pos.offset((corner & 1) == 0 ? -1 : 1, 0, 0))
                && !blocks.contains(pos.offset(0, 0, (corner & 2) == 0 ? -1 : 1))
                && !blocks.contains(pos.offset(0, (corner & 4) == 0 ? 1 : -1, 0));
    }

    /** @param angle turns the picture on that side of the cube */
    private static void face(PoseStack.Pose pose, VertexConsumer buffer, Direction side, int angle, float alpha) {
        Quaternionf turn = new Quaternionf();
        float out = 0.5F;
        if (side.getAxis() == Direction.Axis.Z) {
            turn.rotateAxis(Mth.HALF_PI, 0.0F, 0.0F, -side.getStepZ());
            out *= side.getStepZ();
        } else {
            turn.rotateAxis(Mth.HALF_PI, -side.getStepY(), side.getStepX(), 0.0F);
        }
        turn.mul(Axis.ZP.rotationDegrees(angle - 90.0F));
        int color = ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F);
        vertex(pose, buffer, turn, -0.5F, 0.5F, out, 1.0F, 1.0F, color);
        vertex(pose, buffer, turn, 0.5F, 0.5F, out, 1.0F, 0.0F, color);
        vertex(pose, buffer, turn, 0.5F, -0.5F, out, 0.0F, 0.0F, color);
        vertex(pose, buffer, turn, -0.5F, -0.5F, out, 0.0F, 1.0F, color);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Quaternionf turn, float x, float y, float z, float u, float v, int color) {
        Vector3f at = turn.transform(new Vector3f(x, y, z));
        buffer.addVertex(pose, at.x, at.y, at.z).setUv(u, v).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private ArchitectRenderer() {}
}
