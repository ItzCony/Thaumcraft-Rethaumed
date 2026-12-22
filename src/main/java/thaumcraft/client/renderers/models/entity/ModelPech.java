package thaumcraft.client.renderers.models.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;

/** Port of 1.12.2 ModelPech. */
public class ModelPech extends EntityModel<ModelPech.State> implements ArmedModel<ModelPech.State> {
    public static class State extends ArmedEntityRenderState {
        public int pechType;
        public float mumble;
        public boolean riding;
    }

    private final ModelPart head;
    private final ModelPart jowls;
    private final ModelPart lowerPack;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public ModelPech() {
        super(bake());
        this.head = this.root.getChild("head");
        this.jowls = this.root.getChild("jowls");
        this.lowerPack = this.root.getChild("lower_pack");
        this.rightArm = this.root.getChild("right_arm");
        this.leftArm = this.root.getChild("left_arm");
        this.rightLeg = this.root.getChild("right_leg");
        this.leftLeg = this.root.getChild("left_leg");
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", cube(34, 12).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 10.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -3.0F, 0.3129957F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", cube(35, 1).mirror().addBox(-2.9F, 0.0F, 0.0F, 3.0F, 6.0F, 3.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        root.addOrReplaceChild("left_leg", cube(35, 1).addBox(-0.1F, 0.0F, 0.0F, 3.0F, 6.0F, 3.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        root.addOrReplaceChild("head", cube(2, 11).addBox(-3.5F, -5.0F, -5.0F, 7.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        root.addOrReplaceChild("jowls", cube(1, 21).addBox(-4.0F, -1.0F, -6.0F, 8.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        root.addOrReplaceChild("lower_pack", cube(0, 0).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 10.0F, 3.5F, 0.3013602F, 0.0F, 0.0F));
        root.addOrReplaceChild("upper_pack", cube(64, 1).addBox(-7.5F, -14.0F, 0.0F, 15.0F, 14.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 10.0F, 3.0F, 0.4537856F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_arm", cube(52, 2).mirror().addBox(-2.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(-3.0F, 10.0F, -1.0F));
        root.addOrReplaceChild("left_arm", cube(52, 2).addBox(0.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(3.0F, 10.0F, -1.0F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = Mth.cos(state.walkAnimationPos * 0.6662F) * state.walkAnimationSpeed;
        float back = Mth.cos(state.walkAnimationPos * 0.6662F + Mth.PI) * state.walkAnimationSpeed;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.jowls.yRot = this.head.yRot;
        this.jowls.xRot = this.head.xRot + Mth.PI / 12.0F + stride * 0.25F + 0.34906587F * Mth.abs(Mth.sin(state.mumble / 8.0F));
        this.rightArm.xRot = back;
        this.leftArm.xRot = stride;
        this.rightLeg.xRot = stride * 1.4F;
        this.leftLeg.xRot = back * 1.4F;
        this.lowerPack.yRot = stride * 0.25F;
        this.lowerPack.zRot = stride * 0.25F;
        if (state.riding) {
            this.rightArm.xRot -= Mth.PI / 5.0F;
            this.leftArm.xRot -= Mth.PI / 5.0F;
            this.rightLeg.xRot = -Mth.PI * 2.0F / 5.0F;
            this.leftLeg.xRot = -Mth.PI * 2.0F / 5.0F;
            this.rightLeg.yRot = Mth.PI / 10.0F;
            this.leftLeg.yRot = -Mth.PI / 10.0F;
        }
        float swing = Mth.sin(state.attackTime * Mth.PI);
        float strike = Mth.sin((1.0F - Mth.square(Mth.square(1.0F - state.attackTime))) * Mth.PI);
        this.rightArm.xRot -= strike * 1.2F - swing * (this.head.xRot - 0.7F) * 0.75F;
        this.rightArm.zRot = swing * -0.4F;
        float breathX = Mth.sin(state.ageInTicks * 0.067F) * 0.05F;
        float breathZ = Mth.cos(state.ageInTicks * 0.09F) * 0.05F + 0.05F;
        this.rightArm.zRot += breathZ;
        this.leftArm.zRot -= breathZ;
        this.rightArm.xRot += breathX;
        this.leftArm.xRot -= breathX;
    }

    /** With where 1.12 LayerHeldItemPech put the item. */
    @Override
    public void translateToHand(State state, HumanoidArm arm, PoseStack poseStack) {
        (arm == HumanoidArm.RIGHT ? this.rightArm : this.leftArm).translateAndRotate(poseStack);
        poseStack.translate(0.0F, -0.1F, 0.0625F);
        if ((arm == HumanoidArm.RIGHT ? state.rightHandItemStack : state.leftHandItemStack).getItem() instanceof BowItem) {
            poseStack.translate(-0.075F, -0.1F, 0.0F);
        }
    }
}
