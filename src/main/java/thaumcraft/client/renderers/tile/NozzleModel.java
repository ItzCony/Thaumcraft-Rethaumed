package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** The nozzle of the 1.12.2 ModelBoreBase: joins a device to a tube or buffer. */
final class NozzleModel {
    private static final Identifier TEX_BORE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/bore.png");

    private final ModelPart part;

    NozzleModel() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("nozzle", CubeListBuilder.create()
                .texOffs(106, 42).addBox(2.5F, -2.0F, -2.0F, 5.0F, 4.0F, 4.0F)
                .texOffs(106, 51).addBox(7.0F, -2.5F, -2.5F, 1.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        this.part = LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    /** Draws the nozzle on the side {@code dir} of the block at the origin of the pose. */
    void submit(PoseStack poseStack, SubmitNodeCollector collector, Direction dir, int light) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        switch (dir) {
            case DOWN -> {
                poseStack.translate(-0.5F, 0.5F, 0.0F);
                poseStack.mulPose(Axis.ZN.rotationDegrees(90.0F));
            }
            case UP -> {
                poseStack.translate(0.5F, 0.5F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            }
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case EAST -> {}
        }
        collector.submitModelPart(this.part, poseStack, RenderTypes.entityCutout(TEX_BORE), light, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }
}
