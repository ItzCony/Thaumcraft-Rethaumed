package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockRedstoneRelay;
import thaumcraft.common.tiles.devices.TileRedstoneRelay;

/**
 * Port of 1.12.2 RenderEventHandler.drawTextInAir: the number of the relay knob that the player points at.
 * TODO(goggles): the note of a note block or an arcane ear.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class RelayTextRenderer {
    private static final ContextKey<AirText> TEXT = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "air_text"));
    private static final float SCALE = 0.0125F;

    /** @param yaw degrees that turn it to the player */
    private record AirText(String text, Vec3 pos, float yaw) {}

    private static @Nullable String text() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)
                || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof TileRedstoneRelay relay)) {
            return null;
        }
        BlockState state = relay.getBlockState();
        return switch (BlockRedstoneRelay.knobAt(state, hit.getBlockPos(), mc.player)) {
            case OUT -> "Out: " + relay.getOut();
            case IN -> "In: " + relay.getIn();
            case NONE -> null;
        };
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        String text = text();
        AirText shown = null;
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (text != null && viewer != null) {
            BlockPos block = ((BlockHitResult) Minecraft.getInstance().hitResult).getBlockPos();
            Vec3 pos = Vec3.atCenterOf(block).add(0.0, 0.3, 0.0);
            Vec3 eye = viewer.getPosition(event.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            shown = new AirText(text, pos, (float) Mth.atan2(eye.x - pos.x, eye.z - pos.z) * Mth.RAD_TO_DEG);
        }
        event.getRenderState().setRenderData(TEXT, shown);
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        AirText shown = event.getLevelRenderState().getRenderData(TEXT);
        if (shown == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 at = shown.pos.subtract(event.getLevelRenderState().cameraRenderState.pos);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(shown.yaw + 180.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.scale(SCALE, SCALE, SCALE);
        Font font = Minecraft.getInstance().font;
        event.getSubmitNodeCollector().submitText(pose, 1 - font.width(shown.text) / 2, 1, Component.literal(shown.text).getVisualOrderText(), true,
                Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
        pose.popPose();
    }

    private RelayTextRenderer() {}
}
