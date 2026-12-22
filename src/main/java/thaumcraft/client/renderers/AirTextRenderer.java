package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.items.IGogglesDisplayExtended;
import thaumcraft.common.blocks.devices.BlockRedstoneRelay;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.tiles.devices.TileArcaneEar;
import thaumcraft.common.tiles.devices.TileRedstoneRelay;

/**
 * Port of 1.12.2 RenderEventHandler.drawTextInAir: the number of the relay knob that the player points at, and with goggles
 * the note of a note block or an arcane ear and what an {@link IGogglesDisplayExtended} has to say.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class AirTextRenderer {
    private static final ContextKey<List<AirText>> TEXTS = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "air_text"));
    private static final float SCALE = 0.0125F;

    private record AirText(Component text, Vec3 pos, Font.DisplayMode mode) {}

    private static List<AirText> texts(Minecraft mc, BlockHitResult hit) {
        List<AirText> texts = new ArrayList<>();
        BlockPos pos = hit.getBlockPos();
        Vec3 centre = Vec3.atCenterOf(pos);
        BlockState state = mc.level.getBlockState(pos);
        BlockEntity tile = mc.level.getBlockEntity(pos);
        if (tile instanceof TileRedstoneRelay relay) {
            String knob = switch (BlockRedstoneRelay.knobAt(state, pos, mc.player)) {
                case OUT -> "Out: " + relay.getOut();
                case IN -> "In: " + relay.getIn();
                case NONE -> null;
            };
            if (knob != null) {
                texts.add(new AirText(Component.literal(knob), centre.add(0.0, 0.3, 0.0), Font.DisplayMode.NORMAL));
            }
        }
        if (EntityUtils.hasGoggles(mc.player)) {
            if ((tile instanceof IGogglesDisplayExtended ? tile : state.getBlock()) instanceof IGogglesDisplayExtended display) {
                List<Component> lines = display.getIGogglesText();
                Vec3 at = centre.add(display.getIGogglesTextOffset());
                for (int i = 0; i < lines.size(); i++) {
                    texts.add(new AirText(lines.get(i), at.subtract(0.0, (i - lines.size() / 2.0) / 5.5, 0.0), Font.DisplayMode.SEE_THROUGH));
                }
            }
            int note = tile instanceof TileArcaneEar ear ? ear.note : state.getValueOrElse(NoteBlock.NOTE, -1);
            if (note >= 0) {
                texts.add(new AirText(Component.literal("Note: " + note), centre.add(0.0, 1.0, 0.0), Font.DisplayMode.NORMAL));
            }
        }
        return texts;
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        event.getRenderState().setRenderData(TEXTS,
                mc.player != null && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? texts(mc, hit) : List.of());
    }

    /** The angle that turns something at that place to the viewer. */
    static float yawTo(Vec3 pos, float partial) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        Vec3 eye = viewer == null ? pos : viewer.getPosition(partial);
        return (float) Mth.atan2(eye.x - pos.x, eye.z - pos.z);
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        Font font = Minecraft.getInstance().font;
        for (AirText shown : event.getLevelRenderState().getRenderDataOrDefault(TEXTS, List.of())) {
            Vec3 at = shown.pos.subtract(event.getLevelRenderState().cameraRenderState.pos);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation(yawTo(shown.pos, partial) + Mth.PI));
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.scale(SCALE, SCALE, SCALE);
            event.getSubmitNodeCollector().submitText(pose, 1 - font.width(shown.text) / 2, 1, shown.text.getVisualOrderText(), true,
                    shown.mode, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
            pose.popPose();
        }
    }

    private AirTextRenderer() {}
}
