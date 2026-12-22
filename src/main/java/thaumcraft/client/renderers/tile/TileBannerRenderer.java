package thaumcraft.client.renderers.tile;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.blocks.basic.BlockBannerTC;
import thaumcraft.common.tiles.misc.TileBanner;

/** Port of 1.12.2 TileBannerRenderer and ModelBanner: a cloth that sways on a pole or a wall, with an aspect on it. */
public class TileBannerRenderer implements BlockEntityRenderer<TileBanner, TileBannerRenderer.State> {
    private static final RenderType CULT = type("banner_cultist");
    private static final RenderType BLANK = type("banner_blank");

    private final ModelPart pole;
    private final ModelPart beam;
    private final ModelPart tabs;
    private final ModelPart cloth;

    public static class State extends BlockEntityRenderState {
        boolean wall;
        float rotation;
        /** Of the cloth. The banner of the cult has a picture instead. */
        @Nullable DyeColor dye;
        @Nullable Aspect aspect;
        float sway;
    }

    public TileBannerRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("pole", CubeListBuilder.create().texOffs(62, 0).addBox(0.0F, 0.0F, -1.0F, 2.0F, 31.0F, 2.0F),
                PartPose.offset(-1.0F, -7.0F, -2.0F));
        root.addOrReplaceChild("beam", CubeListBuilder.create().texOffs(30, 0).addBox(-7.0F, -7.0F, -1.0F, 14.0F, 2.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("tabs", CubeListBuilder.create().texOffs(0, 29).addBox(-5.0F, -7.5F, -1.5F, 2.0F, 3.0F, 3.0F)
                .texOffs(0, 29).addBox(3.0F, -7.5F, -1.5F, 2.0F, 3.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("cloth", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, 0.0F, -0.5F, 14.0F, 28.0F, 1.0F),
                PartPose.ZERO);
        ModelPart model = LayerDefinition.create(mesh, 128, 64).bakeRoot();
        this.pole = model.getChild("pole");
        this.beam = model.getChild("beam");
        this.tabs = model.getChild("tabs");
        this.cloth = model.getChild("cloth");
    }

    private static RenderType type(String texture) {
        return RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/" + texture + ".png"));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileBanner banner, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(banner, state, partialTicks, cameraPosition, breakProgress);
        state.wall = banner.getBlockState().getValue(BlockBannerTC.WALL);
        state.rotation = banner.getBlockState().getValue(BlockBannerTC.FACING) * 360 / 16.0F;
        state.dye = ((BlockBannerTC) banner.getBlockState().getBlock()).dye;
        state.aspect = banner.aspect;
        BlockPos pos = banner.getBlockPos();
        float time = pos.getX() * 7 + pos.getY() * 9 + pos.getZ() * 13 + Minecraft.getInstance().player.tickCount + partialTicks;
        state.sway = 0.02F - Mth.sin(time / 11.0F) * 0.02F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        RenderType type = state.dye == null ? CULT : BLANK;
        int color = state.dye == null ? -1 : ARGB.opaque(state.dye.getTextureDiffuseColor());
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F + state.rotation));
        if (state.wall) {
            poseStack.translate(0.0F, 1.0F, -0.4125F);
        } else {
            part(this.pole, state, type, -1, poseStack, collector);
        }
        part(this.beam, state, type, -1, poseStack, collector);
        part(this.tabs, state, type, color, poseStack, collector);
        poseStack.pushPose();
        poseStack.translate(0.0F, -5.0F / 16.0F, 0.0F);
        poseStack.mulPose(Axis.XP.rotation(state.sway));
        part(this.cloth, state, type, color, poseStack, collector);
        poseStack.popPose();
        if (state.aspect != null) {
            poseStack.translate(0.0F, 0.0F, 0.05001F);
            poseStack.scale(0.0375F, 0.0375F, 0.0375F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.mulPose(Axis.XP.rotation(-state.sway * 2.0F));
            int tint = ARGB.color(191, state.aspect.getColor());
            collector.submitCustomGeometry(poseStack, RenderTypes.text(state.aspect.getImage()), (pose, buffer) -> {
                buffer.addVertex(pose, -8.0F, 16.0F, 0.0F).setColor(tint).setUv(0.0F, 1.0F).setLight(state.lightCoords);
                buffer.addVertex(pose, 8.0F, 16.0F, 0.0F).setColor(tint).setUv(1.0F, 1.0F).setLight(state.lightCoords);
                buffer.addVertex(pose, 8.0F, 0.0F, 0.0F).setColor(tint).setUv(1.0F, 0.0F).setLight(state.lightCoords);
                buffer.addVertex(pose, -8.0F, 0.0F, 0.0F).setColor(tint).setUv(0.0F, 0.0F).setLight(state.lightCoords);
            });
        }
        poseStack.popPose();
    }

    private static void part(ModelPart part, State state, RenderType type, int color, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitModelPart(part, poseStack, type, state.lightCoords, OverlayTexture.NO_OVERLAY, null, color, null);
    }

    @Override
    public AABB getRenderBoundingBox(TileBanner banner) {
        return new AABB(banner.getBlockPos()).expandTowards(0.0, 1.0, 0.0).expandTowards(0.0, -1.0, 0.0);
    }
}
