package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** Port of 1.12.2 ModelEldritchGolem. */
public class ModelEldritchGolem extends EntityModel<ModelEldritchGolem.State> {
    public static class State extends LivingEntityRenderState {
        public boolean headless;
        /** What is left of its last blow. */
        public float attackTime;
    }

    private final ModelPart frontcloth1;
    private final ModelPart frontcloth2;
    private final ModelPart cloak1;
    private final ModelPart cloak2;
    private final ModelPart cloak3;
    private final ModelPart head;
    private final ModelPart head2;
    private final ModelPart armL;
    private final ModelPart armR;
    private final ModelPart legL;
    private final ModelPart legR;

    public ModelEldritchGolem() {
        super(bake());
        this.frontcloth1 = this.root.getChild("frontcloth1");
        this.frontcloth2 = this.root.getChild("frontcloth2");
        this.cloak1 = this.root.getChild("cloak1");
        this.cloak2 = this.root.getChild("cloak2");
        this.cloak3 = this.root.getChild("cloak3");
        this.head = this.root.getChild("head");
        this.head2 = this.root.getChild("head2");
        this.armL = this.root.getChild("arm_l");
        this.armR = this.root.getChild("arm_r");
        this.legL = this.root.getChild("leg_l");
        this.legR = this.root.getChild("leg_r");
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.head.visible = !state.headless;
        this.head2.visible = state.headless;
        this.head.yRot = state.yRot / 4.0F * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot / 2.0F * Mth.DEG_TO_RAD;
        this.head2.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head2.xRot = state.xRot * Mth.DEG_TO_RAD;
        float walk = state.walkAnimationPos;
        float speed = state.walkAnimationSpeed;
        this.legR.xRot = Mth.cos(walk * 0.4662F) * 1.4F * speed;
        this.legL.xRot = Mth.cos(walk * 0.4662F + Mth.PI) * 1.4F * speed;
        if (state.attackTime > 0.0F) {
            float swing = -2.0F + 1.5F * (Math.abs(state.attackTime % 10.0F - 5.0F) - 2.5F) / 2.5F;
            this.armR.xRot = swing;
            this.armL.xRot = swing;
        } else {
            this.armR.xRot = Mth.cos(walk * 0.4F + Mth.PI) * speed;
            this.armL.xRot = Mth.cos(walk * 0.4F) * speed;
        }
        float stride = Mth.cos(walk * 0.44F) * 1.4F * speed;
        float forward = Math.min(stride, -stride);
        this.frontcloth1.xRot = forward - 0.1047198F;
        this.frontcloth2.xRot = forward - 0.3316126F;
        this.cloak1.xRot = -forward / 3.0F + 0.1396263F;
        this.cloak2.xRot = -forward / 3.0F + 0.3069452F;
        this.cloak3.xRot = -forward / 3.0F + 0.4465716F;
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("frontcloth1", cube(114, 39).addBox(-1.0F, 1.5F, -3.5F, 6.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, -0.1047198F, 0.0F, 0.0F));
        root.addOrReplaceChild("collar_l", cube(75, 50).addBox(3.5F, -0.5F, -7.0F, 1.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.837758F, 0.0F, 0.0F));
        root.addOrReplaceChild("collar_black", cube(22, 0).addBox(-3.5F, 0.0F, -6.0F, 7.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.837758F, 0.0F, 0.0F));
        root.addOrReplaceChild("cloak1", cube(0, 47).addBox(-5.0F, 1.5F, 4.0F, 10.0F, 12.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.1396263F, 0.0F, 0.0F));
        root.addOrReplaceChild("cloak_cl", cube(0, 43).addBox(3.0F, 0.5F, 2.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.1396263F, 0.0F, 0.0F));
        root.addOrReplaceChild("cloak_cr", cube(0, 43).addBox(-5.0F, 0.5F, 2.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.1396263F, 0.0F, 0.0F));
        root.addOrReplaceChild("cloak3", cube(0, 37).addBox(-5.0F, 17.5F, -0.8F, 10.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.4465716F, 0.0F, 0.0F));
        root.addOrReplaceChild("cloak2", cube(0, 59).addBox(-5.0F, 13.5F, 1.7F, 10.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.3069452F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", cube(47, 12).addBox(-3.5F, -6.0F, -2.5F, 7.0F, 7.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 4.5F, -3.8F, -0.1047198F, 0.0F, 0.0F));
        root.addOrReplaceChild("head2", cube(26, 16).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.1047198F, 0.0F, 0.0F));
        root.addOrReplaceChild("frontcloth0", cube(114, 52).addBox(-3.0F, 3.2F, -3.5F, 6.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.1745329F, 0.0F, 0.0F));
        root.addOrReplaceChild("collar_b", cube(77, 59).addBox(-3.5F, -0.5F, 2.0F, 7.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.837758F, 0.0F, 0.0F));
        root.addOrReplaceChild("torso", cube(34, 45).addBox(-5.0F, 2.5F, -3.0F, 10.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.1745329F, 0.0F, 0.0F));
        root.addOrReplaceChild("collar_r", cube(67, 50).addBox(-4.5F, -0.5F, -7.0F, 1.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.837758F, 0.0F, 0.0F));
        root.addOrReplaceChild("collar_f", cube(77, 59).addBox(-3.5F, -0.5F, -7.0F, 7.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.837758F, 0.0F, 0.0F));
        PartDefinition arml = root.addOrReplaceChild("arm_l", cube(78, 32).mirror().addBox(-0.5F, 1.5F, -2.0F, 4.0F, 13.0F, 5.0F),
                PartPose.offsetAndRotation(5.0F, 3.0F, -2.0F, 0.0F, 0.0F, -0.1047198F));
        arml.addOrReplaceChild("shoulder_l", cube(0, 0).mirror().addBox(0.3F, -1.0F, -3.0F, 4.0F, 5.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -1.186824F));
        arml.addOrReplaceChild("shoulder_l0", cube(56, 31).mirror().addBox(-0.5F, -1.5F, -2.5F, 5.0F, 6.0F, 6.0F), PartPose.ZERO);
        arml.addOrReplaceChild("shoulder_l1", cube(0, 23).mirror().addBox(2.3F, 4.0F, -2.5F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, -1.186824F));
        arml.addOrReplaceChild("shoulder_l2", cube(0, 12).mirror().addBox(0.3F, 4.0F, -3.0F, 2.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -1.186824F));
        PartDefinition armr = root.addOrReplaceChild("arm_r", cube(78, 32).addBox(-3.5F, 1.5F, -2.0F, 4.0F, 13.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, 3.0F, -2.0F, 0.0F, 0.0F, 0.1047198F));
        armr.addOrReplaceChild("shoulder_r", cube(0, 0).addBox(-4.3F, -1.0F, -3.0F, 4.0F, 5.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 1.186824F));
        armr.addOrReplaceChild("shoulder_r0", cube(56, 31).addBox(-4.5F, -1.5F, -2.5F, 5.0F, 6.0F, 6.0F), PartPose.ZERO);
        armr.addOrReplaceChild("shoulder_r1", cube(0, 23).addBox(-3.3F, 4.0F, -2.5F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, 1.186824F));
        armr.addOrReplaceChild("shoulder_r2", cube(0, 12).addBox(-2.3F, 4.0F, -3.0F, 2.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 1.186824F));
        root.addOrReplaceChild("backpanel_r1", cube(96, 7).addBox(0.0F, 2.5F, -2.5F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.1396263F));
        root.addOrReplaceChild("waist_r1", cube(96, 14).addBox(-3.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.1396263F));
        root.addOrReplaceChild("waist_r2", cube(116, 13).addBox(-3.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.1396263F));
        root.addOrReplaceChild("waist_r3", cube(114, 5).mirror().addBox(-2.0F, 2.5F, -2.5F, 2.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.1396263F));
        root.addOrReplaceChild("leg_r", cube(79, 19).addBox(-2.5F, 2.5F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(-2.0F, 12.5F, 0.0F));
        root.addOrReplaceChild("waist_l1", cube(96, 14).addBox(-2.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, -0.1396263F));
        root.addOrReplaceChild("waist_l2", cube(116, 13).addBox(2.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, -0.1396263F));
        root.addOrReplaceChild("waist_l3", cube(114, 5).addBox(0.0F, 2.5F, -2.5F, 2.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, -0.1396263F));
        root.addOrReplaceChild("frontcloth2", cube(114, 47).addBox(-1.0F, 8.5F, -1.5F, 6.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 11.0F, 0.0F, -0.3316126F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_l1", cube(96, 7).addBox(-2.0F, 2.5F, -2.5F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.0F, 0.0F, -0.1396263F));
        root.addOrReplaceChild("leg_l", cube(79, 19).addBox(-1.5F, 2.5F, -2.0F, 4.0F, 9.0F, 4.0F), PartPose.offset(2.0F, 12.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }
}
