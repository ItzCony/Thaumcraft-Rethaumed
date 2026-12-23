package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;

/** Port of the 1.12.2 RenderEventHandler.drawSeals: seals show to whoever holds something for golems, through walls while crouching. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class SealRenderer {
    private static final ContextKey<View> VIEW = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "seals"));
    private static final double RANGE = 256.0;
    private static final int PIXELS = 16;
    private static final Identifier RING = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/seal_area.png");
    private static final Identifier CORNER = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/frame_corner.png");
    private static final Layers NORMAL = new Layers(ParticleEngine.plainSolid("thaumcraft_seal", TextureAtlas.LOCATION_ITEMS),
            ParticleEngine.plain("thaumcraft_seal_ring", RING, true), ParticleEngine.plain("thaumcraft_seal_corner", CORNER, true));
    private static final Layers THROUGH_WALLS = new Layers(ParticleEngine.plain("thaumcraft_seal_no_depth", TextureAtlas.LOCATION_ITEMS, false),
            ParticleEngine.plain("thaumcraft_seal_ring_no_depth", RING, false), ParticleEngine.plain("thaumcraft_seal_corner_no_depth", CORNER, false));

    /** By corner of the area, as 2x + y before the first two of 1.12 and back again after: its sides, and how the picture lies on them. */
    private static final int[][] CORNER_ANGLES =
            {{0, 270, 0}, {270, 180, 270}, {90, 0, 90}, {180, 90, 180}, {180, 180, 0}, {90, 270, 270}, {270, 90, 90}, {0, 0, 180}};

    private record Layers(RenderType icon, RenderType ring, RenderType corner) {}

    /** @param area the blocks at its corners, or null when it has none */
    private record Seal(SealPos pos, TextureAtlasSprite icon, boolean dark, float alpha, int color, @Nullable AABB area) {}

    private record View(List<Seal> seals, float ticks, boolean throughWalls) {}

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof ISealDisplayer || player.getOffhandItem().getItem() instanceof ISealDisplayer)) {
            return;
        }
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float ticks = player.tickCount + partial;
        List<Seal> seals = new ArrayList<>();
        for (SealEntity seal : SealHandler.getSeals(player.level())) {
            SealPos at = seal.getSealPos();
            double distance = at.pos().distToCenterSqr(player.position());
            if (distance <= RANGE) {
                boolean dark = seal.isStoppedByRedstone(player.level());
                if (dark && player.getRandom().nextFloat() < partial / 12.0F) {
                    spark(at, player.getRandom());
                    dark = false;
                }
                seals.add(new Seal(at, Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).getSprite(seal.getSeal().getSealIcon()), dark,
                        1.0F - (float) (distance / RANGE), color(seal, ticks),
                        seal.getSeal() instanceof ISealConfigArea ? GolemHelper.getBoundsForArea(seal) : null));
            }
        }
        if (!seals.isEmpty()) {
            event.getRenderState().setRenderData(VIEW, new View(seals, ticks, player.isShiftKeyDown()));
        }
    }

    private static void spark(SealPos at, RandomSource random) {
        Vec3 out = at.pos().getCenter().relative(at.face(), 0.66);
        FXDispatcher.INSTANCE.spark(out.x, out.y, out.z, 2.0F, 0.8F - random.nextFloat() * 0.2F, 0.0F, 0.0F, 1.0F);
    }

    private static int color(SealEntity seal, float ticks) {
        if (seal.getColor() > 0) {
            return DyeColor.byId(seal.getColor() - 1).getTextureDiffuseColor();
        }
        BlockPos pos = seal.getSealPos().pos();
        return ARGB.colorFromFloat(1.0F, 0.7F + Mth.sin((ticks + pos.getX()) / 4.0F) * 0.1F, 0.7F + Mth.sin((ticks + pos.getY()) / 5.0F) * 0.1F,
                0.7F + Mth.sin((ticks + pos.getZ()) / 6.0F) * 0.1F);
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        View view = event.getLevelRenderState().getRenderData(VIEW);
        if (view == null) {
            return;
        }
        Layers layers = view.throughWalls ? THROUGH_WALLS : NORMAL;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        for (Seal seal : view.seals) {
            Vec3 at = Vec3.atCenterOf(seal.pos.pos()).subtract(event.getLevelRenderState().cameraRenderState.pos);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            collector.submitCustomGeometry(pose, layers.ring, (last, buffer) -> ArchitectRenderer.face(last, buffer, new Vector3f(), seal.pos.face(), 0.51F,
                    view.ticks % 360.0F + 90.0F, 0.9F, ARGB.color(seal.alpha * 0.8F, seal.color)));
            if (seal.area != null) {
                collector.submitCustomGeometry(pose, layers.corner, (last, buffer) -> corners(last, buffer, seal));
            }
            turnToSide(pose, seal.pos.face());
            collector.submitCustomGeometry(pose, layers.icon, (last, buffer) -> icon(last, buffer, seal.icon, view.throughWalls ? 0.0F : 0.1F,
                    ARGB.colorFromFloat(seal.alpha, seal.dark ? 0.5F : 1.0F, seal.dark ? 0.5F : 1.0F, seal.dark ? 0.5F : 1.0F)));
            pose.popPose();
        }
    }

    private static void corners(PoseStack.Pose pose, VertexConsumer buffer, Seal seal) {
        AABB area = seal.area.move(seal.pos.pos().multiply(-1));
        int color = ARGB.color(seal.alpha * 0.7F, seal.color);
        for (int i = 0; i < CORNER_ANGLES.length; i++) {
            boolean up = i % 2 == 1;
            boolean east = i >= 2 && i < 6;
            boolean south = i >= 4;
            Vector3f at = new Vector3f((float) (east ? area.maxX - 1.0 : area.minX), (float) (up ? area.maxY - 1.0 : area.minY),
                    (float) (south ? area.maxZ - 1.0 : area.minZ));
            Direction[] sides = {up ? Direction.UP : Direction.DOWN, south ? Direction.SOUTH : Direction.NORTH, east ? Direction.EAST : Direction.WEST};
            for (int side = 0; side < sides.length; side++) {
                ArchitectRenderer.face(pose, buffer, at, sides[side], 0.49F, CORNER_ANGLES[i][side], 1.0F, color);
            }
        }
    }

    /** 1.12 translateSeal: to the lower corner of the picture on the side of the block, half as large as that. */
    private static void turnToSide(PoseStack pose, Direction side) {
        switch (side) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            case SOUTH -> {}
            case NORTH -> pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        }
        pose.translate(-0.25F, -0.25F, 0.55F);
        pose.scale(0.5F, 0.5F, 0.5F);
    }

    /** 1.12 UtilsFX.renderTextureIn3D. sic: it is a mirror image. */
    private static void icon(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite icon, float thickness, int color) {
        float left = icon.getU1();
        float right = icon.getU0();
        float bottom = icon.getV1();
        float top = icon.getV0();
        for (float z : new float[] {0.0F, -thickness}) {
            vertex(pose, buffer, 0.0F, 0.0F, z, left, bottom, color);
            vertex(pose, buffer, 1.0F, 0.0F, z, right, bottom, color);
            vertex(pose, buffer, 1.0F, 1.0F, z, right, top, color);
            vertex(pose, buffer, 0.0F, 1.0F, z, left, top, color);
        }
        if (thickness == 0.0F) {
            return;
        }
        for (int i = 0; i < PIXELS; i++) {
            float u = Mth.lerp((i + 0.5F) / PIXELS, left, right);
            float v = Mth.lerp((i + 0.5F) / PIXELS, bottom, top);
            for (float edge : new float[] {(float) i / PIXELS, (i + 1.0F) / PIXELS}) {
                vertex(pose, buffer, edge, 0.0F, -thickness, u, bottom, color);
                vertex(pose, buffer, edge, 0.0F, 0.0F, u, bottom, color);
                vertex(pose, buffer, edge, 1.0F, 0.0F, u, top, color);
                vertex(pose, buffer, edge, 1.0F, -thickness, u, top, color);
                vertex(pose, buffer, 0.0F, edge, 0.0F, left, v, color);
                vertex(pose, buffer, 1.0F, edge, 0.0F, right, v, color);
                vertex(pose, buffer, 1.0F, edge, -thickness, right, v, color);
                vertex(pose, buffer, 0.0F, edge, -thickness, left, v, color);
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int color) {
        buffer.addVertex(pose, x, y, z).setUv(u, v).setColor(color).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private SealRenderer() {}
}
