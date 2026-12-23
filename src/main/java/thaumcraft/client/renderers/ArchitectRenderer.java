package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.items.IArchitect;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.init.ModBlocks;

/** Port of the 1.12.2 WandRenderingHandler overlay: a glowing frame around the blocks an {@link IArchitect} picks. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class ArchitectRenderer {
    private static final ContextKey<Plan> PLAN = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "architect_plan"));
    private static final RenderType SIDE = ParticleEngine.seeThroughAdditive("thaumcraft_frame_side", "textures/misc/frame_side.png");
    private static final RenderType CORNER = ParticleEngine.seeThroughAdditive("thaumcraft_frame_corner", "textures/misc/frame_corner.png");
    private static final RenderType ARROWS = ParticleEngine.seeThroughAdditive("thaumcraft_architect_arrows", "textures/misc/architect_arrows.png");

    /** By side of the block: the corners of the cube that it has, as x + 2z + 4 for the lower ones. */
    private static final int[][] CORNERS = {{4, 5, 6, 7}, {0, 1, 2, 3}, {0, 1, 4, 5}, {2, 3, 6, 7}, {0, 2, 4, 6}, {1, 3, 5, 7}};
    private static final int[][] CORNER_ANGLES = {{0, 90, 270, 180}, {270, 180, 0, 90}, {180, 90, 270, 0}, {0, 270, 90, 180}, {270, 180, 0, 90}, {180, 270, 90, 0}};

    /**
     * @param at       the block the player points at
     * @param axes     those with arrows
     * @param replaces whether there is no other outline
     */
    private record Plan(Set<BlockPos> blocks, BlockPos at, List<Direction.Axis> axes, boolean replaces) {}

    private static @Nullable Plan plan() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof IArchitect architect) {
                if (!(architect.getArchitectMOP(stack, mc.level, mc.player) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                    return null;
                }
                Direction side = hit.getDirection();
                Set<BlockPos> blocks = new HashSet<>(architect.getArchitectBlocks(stack, mc.level, hit.getBlockPos(), side, mc.player));
                return blocks.isEmpty() ? null : new Plan(blocks, hit.getBlockPos(),
                        Arrays.stream(Direction.Axis.values()).filter(axis -> architect.showAxis(stack, mc.level, mc.player, side, axis)).toList(),
                        architect.useBlockHighlight(stack));
            }
        }
        return null;
    }

    @SubscribeEvent
    static void onOutline(ExtractBlockOutlineRenderStateEvent event) {
        Plan plan = plan();
        // there was none around a hole in 1.12
        if (plan != null && plan.replaces() || event.getBlockState().is(ModBlocks.HOLE)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        Plan plan = plan();
        if (plan != null) {
            event.getRenderState().setRenderData(PLAN, plan);
        }
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        Plan plan = event.getLevelRenderState().getRenderData(PLAN);
        if (plan == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 origin = Vec3.atCenterOf(plan.at()).subtract(event.getLevelRenderState().cameraRenderState.pos);
        pose.pushPose();
        pose.translate(origin.x, origin.y, origin.z);
        Set<BlockPos> blocks = plan.blocks();
        event.getSubmitNodeCollector().submitCustomGeometry(pose, SIDE, (last, buffer) -> forEachFace(plan,
                (at, pos, side) -> face(last, buffer, at, side, 0, 0.1F)));
        event.getSubmitNodeCollector().submitCustomGeometry(pose, CORNER, (last, buffer) -> forEachFace(plan, (at, pos, side) -> {
            for (int i = 0; i < 4; i++) {
                if (isOuterCorner(blocks, pos, CORNERS[side.ordinal()][i])) {
                    face(last, buffer, at, side, CORNER_ANGLES[side.ordinal()][i], 0.66F);
                }
            }
        }));
        if (!plan.axes().isEmpty()) {
            event.getSubmitNodeCollector().submitCustomGeometry(pose, ARROWS, (last, buffer) -> plan.axes().forEach(axis -> arrows(last, buffer, plan.at(), axis)));
        }
        pose.popPose();
    }

    private interface FaceConsumer {
        /** @param at the middle of the block, from that of the one the player points at */
        void accept(Vector3f at, BlockPos pos, Direction side);
    }

    /** All sides without another block of the plan. */
    private static void forEachFace(Plan plan, FaceConsumer consumer) {
        for (BlockPos pos : plan.blocks()) {
            Vector3f at = new Vector3f(pos.getX() - plan.at().getX(), pos.getY() - plan.at().getY(), pos.getZ() - plan.at().getZ());
            for (Direction side : Direction.values()) {
                if (!plan.blocks().contains(pos.relative(side))) {
                    consumer.accept(at, pos, side);
                }
            }
        }
    }

    /** 1.12 drawArchitectAxis: two crossed pictures of arrows along the axis, in a colour that wavers. */
    private static void arrows(PoseStack.Pose pose, VertexConsumer buffer, BlockPos pos, Direction.Axis axis) {
        int ticks = Minecraft.getInstance().player.tickCount;
        int color = ARGB.colorFromFloat(1.0F, Mth.sin(ticks / 4.0F + pos.getX()) * 0.2F + 0.3F, Mth.sin(ticks / 3.0F + pos.getY()) * 0.2F + 0.3F,
                Mth.sin(ticks / 2.0F + pos.getZ()) * 0.2F + 0.8F);
        Quaternionf turn = Axis.XP.rotationDegrees(90.0F);
        switch (axis) {
            case X -> turn.mul(Axis.ZP.rotationDegrees(90.0F));
            case Y -> turn.mul(Axis.XP.rotationDegrees(90.0F));
            case Z -> {}
        }
        quad(pose, buffer, new Vector3f(), turn, 0.0F, 1.0F, color);
        quad(pose, buffer, new Vector3f(), turn.mul(Axis.YP.rotationDegrees(90.0F)), 0.0F, 1.0F, color);
    }

    /** Whether none of the three neighbours at a corner of the cube is outlined as well. */
    private static boolean isOuterCorner(Set<BlockPos> blocks, BlockPos pos, int corner) {
        return !blocks.contains(pos.offset((corner & 1) == 0 ? -1 : 1, 0, 0))
                && !blocks.contains(pos.offset(0, 0, (corner & 2) == 0 ? -1 : 1))
                && !blocks.contains(pos.offset(0, (corner & 4) == 0 ? 1 : -1, 0));
    }

    /** @param angle turns the picture on that side of the cube */
    private static void face(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, Direction side, int angle, float alpha) {
        face(pose, buffer, at, side, 0.5F, angle, 1.0F, ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F));
    }

    /**
     * A picture before the side of a block.
     *
     * @param at  the middle of the block
     * @param out how far from there
     */
    static void face(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, Direction side, float out, float angle, float size, int color) {
        Quaternionf turn = new Quaternionf();
        if (side.getAxis() == Direction.Axis.Z) {
            turn.rotateAxis(Mth.HALF_PI, 0.0F, 0.0F, -side.getStepZ());
            out *= side.getStepZ();
        } else {
            turn.rotateAxis(Mth.HALF_PI, -side.getStepY(), side.getStepX(), 0.0F);
        }
        turn.mul(Axis.ZP.rotationDegrees(angle - 90.0F));
        quad(pose, buffer, at, turn, out, size, color);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, Quaternionf turn, float z, float size, int color) {
        for (float[] corner : new float[][] {{-0.5F, 0.5F, 1.0F, 1.0F}, {0.5F, 0.5F, 1.0F, 0.0F}, {0.5F, -0.5F, 0.0F, 0.0F}, {-0.5F, -0.5F, 0.0F, 1.0F}}) {
            Vector3f vertex = turn.transform(new Vector3f(corner[0] * size, corner[1] * size, z)).add(at);
            buffer.addVertex(pose, vertex.x, vertex.y, vertex.z).setUv(corner[2], corner[3]).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
        }
    }

    private ArchitectRenderer() {}
}
