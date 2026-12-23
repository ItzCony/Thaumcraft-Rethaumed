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

/** Port of 1.12.2 ModelEldritchGuardian: a hooded robe with nobody in it. The warden wears it as well. */
public class ModelEldritchGuardian extends EntityModel<ModelEldritchGuardian.State> {
    public static class State extends LivingEntityRenderState {
        /** Left and right, how high an arm goes when it throws. */
        public float liftLeft;
        public float liftRight;
    }

    private final ModelPart hood1;
    private final ModelPart armL1;
    private final ModelPart armR1;
    private final ModelPart legpanelC1;
    private final ModelPart legpanelC2;
    private final ModelPart legpanelC3;
    private final ModelPart cloak1;
    private final ModelPart cloak2;
    private final ModelPart cloak3;
    private final ModelPart sidepanelL2;
    private final ModelPart sidepanelL3;
    private final ModelPart sidepanelL4;
    private final ModelPart sidepanelR2;
    private final ModelPart sidepanelR3;
    private final ModelPart sidepanelR4;

    public ModelEldritchGuardian() {
        super(bake());
        this.hood1 = this.root.getChild("hood1");
        this.armL1 = this.root.getChild("arm_l1");
        this.armR1 = this.root.getChild("arm_r1");
        this.legpanelC1 = this.root.getChild("legpanel_c1");
        this.legpanelC2 = this.legpanelC1.getChild("legpanel_c2");
        this.legpanelC3 = this.legpanelC2.getChild("legpanel_c3");
        this.cloak1 = this.root.getChild("cloak1");
        this.cloak2 = this.cloak1.getChild("cloak2");
        this.cloak3 = this.cloak2.getChild("cloak3");
        this.sidepanelL2 = this.root.getChild("sidepanel_l2");
        this.sidepanelL3 = this.sidepanelL2.getChild("sidepanel_l3");
        this.sidepanelL4 = this.sidepanelL3.getChild("sidepanel_l4");
        this.sidepanelR2 = this.root.getChild("sidepanel_r2");
        this.sidepanelR3 = this.sidepanelR2.getChild("sidepanel_r3");
        this.sidepanelR4 = this.sidepanelR3.getChild("sidepanel_r4");
        this.root.getChild("hood_eye").visible = false; // see bakeEye
    }

    /** What glows in the hood of the warden, around its own joint. */
    public static ModelPart bakeEye() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hood_eye", cube(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.hood1.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.hood1.xRot = state.xRot * Mth.DEG_TO_RAD;
        float time = state.ageInTicks;
        this.armL1.xRot = -1.0F - state.liftLeft + Mth.sin((time + 20.0F) / 10.0F) * 0.08F;
        this.armR1.xRot = -1.0F - state.liftRight + Mth.sin(time / 10.0F) * 0.08F;
        this.legpanelC1.xRot = -0.15F + Mth.sin(time / 8.0F) * 0.12F;
        this.legpanelC2.xRot = Mth.sin((time - 5.0F) / 8.0F) * 0.13F;
        this.legpanelC3.xRot = Mth.sin((time - 10.0F) / 8.0F) * 0.14F;
        this.cloak1.xRot = 0.2F + Mth.sin(time / 7.0F) * 0.08F;
        this.cloak2.xRot = Mth.sin((time - 5.0F) / 7.0F) * 0.1F;
        this.cloak3.xRot = Mth.sin((time - 10.0F) / 7.0F) * 0.12F;
        this.sidepanelL2.zRot = -0.2F + Mth.sin((time + 10.0F) / 8.0F) * 0.12F;
        this.sidepanelL3.zRot = Mth.sin((time + 5.0F) / 8.0F) * 0.13F;
        this.sidepanelL4.zRot = Mth.sin(time / 8.0F) * 0.14F;
        this.sidepanelR2.zRot = 0.2F + Mth.sin((time - 5.0F) / 8.0F) * 0.12F;
        this.sidepanelR3.zRot = Mth.sin((time - 10.0F) / 8.0F) * 0.13F;
        this.sidepanelR4.zRot = Mth.sin((time - 15.0F) / 8.0F) * 0.14F;
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("belt_r", cube(76, 44).addBox(-5.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("mbelt", cube(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8.0F, 4.0F, 1.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("mbelt_l", cube(76, 44).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("mbelt_r", cube(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("belt_l", cube(76, 44).addBox(4.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("chestplate", cube(56, 45).addBox(-4.0F, 1.0F, -4.0F, 8.0F, 7.0F, 2.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition hood1 = root.addOrReplaceChild("hood1", cube(40, 12).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));
        hood1.addOrReplaceChild("hood2", cube(36, 28).addBox(-3.5F, -8.7F, 2.0F, 7.0F, 7.0F, 3.0F), PartPose.rotation(-0.2268928F, 0.0F, 0.0F));
        hood1.addOrReplaceChild("hood3", cube(22, 19).addBox(-3.0F, -9.0F, 2.5F, 6.0F, 6.0F, 3.0F), PartPose.rotation(-0.3490659F, 0.0F, 0.0F));
        hood1.addOrReplaceChild("hood4", cube(40, 4).addBox(-2.5F, -9.7F, 3.5F, 5.0F, 5.0F, 3.0F), PartPose.rotation(-0.5759587F, 0.0F, 0.0F));
        root.addOrReplaceChild("backplate", cube(36, 45).addBox(-4.0F, 1.0F, 2.0F, 8.0F, 11.0F, 2.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("shoulderplate_top_r", cube(110, 37).addBox(-5.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F));
        root.addOrReplaceChild("shoulderplate_r1", cube(110, 45).addBox(3.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F));
        root.addOrReplaceChild("shoulderplate_r2", cube(94, 45).addBox(-3.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F));
        root.addOrReplaceChild("shoulderplate_r3", cube(94, 45).addBox(-2.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F));
        root.addOrReplaceChild("shoulder_r", cube(56, 35).addBox(-3.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.122173F, 0.0349066F));
        PartDefinition arml1 = root.addOrReplaceChild("arm_l1", cube(72, 8).addBox(-1.0F, 2.5F, -1.5F, 4.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.9599311F, -0.1047198F, -0.1919862F));
        arml1.addOrReplaceChild("arm_l2", cube(76, 28).addBox(-1.0F, 9.5F, 3.5F, 4.0F, 3.0F, 3.0F), PartPose.ZERO);
        arml1.addOrReplaceChild("arm_l3", cube(76, 23).addBox(-1.0F, 6.5F, 3.5F, 4.0F, 3.0F, 2.0F), PartPose.ZERO);
        PartDefinition armr1 = root.addOrReplaceChild("arm_r1", cube(72, 8).addBox(-3.0F, 2.5F, -1.5F, 4.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.9599311F, 0.1047198F, 0.1919862F));
        armr1.addOrReplaceChild("arm_r2", cube(76, 28).addBox(-3.0F, 9.5F, 3.5F, 4.0F, 3.0F, 3.0F), PartPose.ZERO);
        armr1.addOrReplaceChild("arm_r3", cube(76, 23).addBox(-3.0F, 6.5F, 3.5F, 4.0F, 3.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("shoulder_l", cube(56, 35).mirror().addBox(-1.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.122173F, -0.0349066F));
        root.addOrReplaceChild("shoulderplate_ltop", cube(110, 37).addBox(3.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F));
        root.addOrReplaceChild("shoulderplate_l1", cube(110, 45).addBox(-4.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, -4.0F, 0.0F, -0.3665191F, 0.3141593F, 0.4363323F));
        root.addOrReplaceChild("shoulderplate_l2", cube(94, 45).addBox(2.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F));
        root.addOrReplaceChild("shoulderplate_l3", cube(94, 45).addBox(1.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, -4.0F, 0.0F, -0.3665191F, -0.3141593F, -0.4363323F));
        root.addOrReplaceChild("legpanel_r4", cube(0, 43).addBox(-3.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("legpanel_r5", cube(0, 47).addBox(-3.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("legpanel_r6", cube(6, 43).addBox(-3.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_r1", cube(0, 18).addBox(-3.0F, 0.5F, 2.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_r2", cube(0, 18).addBox(-3.0F, 2.5F, 1.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_r3", cube(0, 18).addBox(-3.0F, 4.5F, 0.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_l3", cube(0, 18).addBox(-2.0F, 4.5F, 0.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("legpanel_l4", cube(0, 43).addBox(1.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("legpanel_l5", cube(0, 47).addBox(1.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("legpanel_l6", cube(6, 43).addBox(1.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, -0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_l1", cube(0, 18).addBox(-2.0F, 0.5F, 2.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        root.addOrReplaceChild("backpanel_l2", cube(0, 18).addBox(-2.0F, 2.5F, 1.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.4363323F, 0.0F, 0.0F));
        PartDefinition cloak1 = root.addOrReplaceChild("cloak1", cube(106, 0).addBox(0.0F, 0.0F, -0.5F, 10.0F, 18.0F, 1.0F),
                PartPose.offset(-5.0F, -6.0F, 4.0F));
        PartDefinition cloak2 = cloak1.addOrReplaceChild("cloak2", cube(106, 19).addBox(0.0F, 0.0F, -0.5F, 10.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        cloak2.addOrReplaceChild("cloak3", cube(106, 24).addBox(0.0F, 0.0F, -0.5F, 10.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("sidepanel_r1", cube(0, 22).addBox(-2.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.4363323F));
        root.addOrReplaceChild("sidepanel_l1", cube(0, 22).addBox(1.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(2.0F, 6.0F, 0.0F, 0.0F, 0.0F, -0.4363323F));
        PartDefinition sidepanell2 = root.addOrReplaceChild("sidepanel_l2", cube(0, 54).addBox(0.0F, 0.0F, -0.5F, 1.0F, 5.0F, 5.0F),
                PartPose.offsetAndRotation(4.5F, 9.5F, -2.0F, 0.0F, 0.0F, -0.122173F));
        PartDefinition sidepanell3 = sidepanell2.addOrReplaceChild("sidepanel_l3", cube(0, 35).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, -0.296706F));
        sidepanell3.addOrReplaceChild("sidepanel_l4", cube(24, 35).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
        PartDefinition sidepanelr2 = root.addOrReplaceChild("sidepanel_r2", cube(0, 54).addBox(0.0F, 0.0F, -0.5F, 1.0F, 5.0F, 5.0F),
                PartPose.offsetAndRotation(-4.5F, 9.5F, -2.0F, 0.0F, 0.0F, 0.122173F));
        PartDefinition sidepanelr3 = sidepanelr2.addOrReplaceChild("sidepanel_r3", cube(0, 35).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.296706F));
        sidepanelr3.addOrReplaceChild("sidepanel_r4", cube(24, 35).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
        PartDefinition legpanelc1 = root.addOrReplaceChild("legpanel_c1", cube(16, 45).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 8.0F, 1.0F),
                PartPose.offset(0.0F, 5.5F, -3.0F));
        PartDefinition legpanelc2 = legpanelc1.addOrReplaceChild("legpanel_c2", cube(16, 54).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        legpanelc2.addOrReplaceChild("legpanel_c3", cube(32, 59).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("hood_eye", cube(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }
}
