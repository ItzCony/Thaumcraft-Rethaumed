package thaumcraft.client.renderers.models.gear;

import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;


/** Port of 1.12.2 ModelLeaderArmor: the armor of a Crimson Praetor. */
public class ModelLeaderArmor extends ModelCustomArmor {
    private final List<ModelPart> clothRight = this.find("leg_cloth_r");
    private final List<ModelPart> clothLeft = this.find("leg_cloth_l");
    private final List<ModelPart> cloak1 = this.find("cloak1");
    private final List<ModelPart> cloak2 = this.find("cloak2");
    private final List<ModelPart> cloak3 = this.find("cloak3");

    public ModelLeaderArmor(HumanoidModel<?> worn, EquipmentSlot slot) {
        super(worn, root -> shape(root, slot));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float right = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
        float forward = Math.min(right, -right);
        this.clothRight.forEach(part -> part.xRot = right - 0.1047198F);
        this.clothLeft.forEach(part -> part.xRot = -right - 0.1047198F);
        this.cloak1.forEach(part -> part.xRot = -forward / 2.0F + 0.1396263F);
        this.cloak2.forEach(part -> part.xRot = -forward / 2.0F + 0.3069452F);
        this.cloak3.forEach(part -> part.xRot = -forward / 2.0F + 0.4465716F);
    }

    private static void shape(PartDefinition root, EquipmentSlot slot) {
        switch (slot) {
            case HEAD -> {
                PartDefinition head = root.getChild("head");
                head.addOrReplaceChild("helmet", cube(41, 8).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
            }
            case CHEST -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8.0F, 4.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_l", cube(76, 44).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("belt_l", cube(76, 44).addBox(4.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("belt_r", cube(76, 44).addBox(-5.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("chestplate", cube(56, 45).addBox(-4.0F, 1.0F, -3.8F, 8.0F, 7.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("chest_ornament", cube(76, 53).addBox(-2.5F, 3.0F, -4.8F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("chest_cloth_r", cube(20, 47).addBox(-4.5F, 1.2F, -4.5F, 3.0F, 9.0F, 1.0F), PartPose.rotation(0.0663225F, 0.0F, 0.0F));
                body.addOrReplaceChild("chest_cloth_l", cube(20, 47).mirror().addBox(1.5F, 1.2F, -4.5F, 3.0F, 9.0F, 1.0F), PartPose.rotation(0.0663225F, 0.0F, 0.0F));
                body.addOrReplaceChild("leg_cloth_r", cube(20, 55).addBox(0.0F, 0.0F, 0.0F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 10.4F, -3.9F, -0.0349066F, 0.0F, 0.0F));
                body.addOrReplaceChild("leg_cloth_l", cube(20, 55).mirror().addBox(0.0F, 0.0F, 0.0F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 10.4F, -3.9F, -0.0349066F, 0.0F, 0.0F));
                body.addOrReplaceChild("backplate", cube(36, 45).addBox(-4.0F, 1.0F, 2.0F, 8.0F, 11.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("collar_b", cube(17, 26).addBox(-4.5F, -1.5F, 7.0F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("collar_r", cube(17, 11).addBox(-5.5F, -1.5F, -3.0F, 1.0F, 4.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("collar_l", cube(17, 11).addBox(4.5F, -1.5F, -3.0F, 1.0F, 4.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("collar_f", cube(17, 31).addBox(-4.5F, -1.5F, -3.0F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.5F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak1", cube(0, 47).addBox(-4.5F, 2.0F, 1.0F, 9.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.1396263F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak2", cube(0, 59).addBox(-4.5F, 14.0F, -1.3F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.3069452F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak3", cube(0, 59).addBox(-4.5F, 17.0F, -3.7F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.4465716F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak_tl", cube(0, 43).addBox(2.5F, 1.0F, -1.0F, 2.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.1396263F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak_tr", cube(0, 43).addBox(-4.5F, 1.0F, -1.0F, 2.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.1396263F, 0.0F, 0.0F));
                PartDefinition rightArm = root.getChild("right_arm");
                rightArm.addOrReplaceChild("shoulder_r", cube(56, 35).addBox(-3.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("shoulder_r1", cube(0, 0).addBox(-4.3F, -1.5F, -3.0F, 3.0F, 5.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r2", cube(0, 19).addBox(-3.3F, 3.5F, -2.5F, 1.0F, 1.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r3", cube(0, 11).addBox(-2.3F, 3.5F, -3.0F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r4", cube(18, 4).addBox(-2.3F, -1.5F, -4.0F, 1.0F, 6.0F, 1.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r5", cube(18, 4).addBox(-2.3F, -1.5F, 3.0F, 1.0F, 6.0F, 1.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("gauntlet_r", cube(100, 26).addBox(-3.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntlet_r2", cube(102, 37).addBox(-5.0F, 3.5F, -2.0F, 1.0F, 5.0F, 4.0F), PartPose.rotation(0.0F, 0.0F, -0.1675516F));
                rightArm.addOrReplaceChild("gauntletstrap_r1", cube(84, 31).addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntletstrap_r2", cube(84, 31).addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                PartDefinition leftArm = root.getChild("left_arm");
                leftArm.addOrReplaceChild("shoulder_l", cube(56, 35).addBox(-1.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("shoulder_l1", cube(0, 0).addBox(1.3F, -1.5F, -3.0F, 3.0F, 5.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l2", cube(0, 19).mirror().addBox(2.3F, 3.5F, -2.5F, 1.0F, 1.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l3", cube(0, 11).addBox(1.3F, 3.5F, -3.0F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l4", cube(18, 4).addBox(1.3F, -1.5F, -4.0F, 1.0F, 6.0F, 1.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l5", cube(18, 4).addBox(1.3F, -1.5F, 3.0F, 1.0F, 6.0F, 1.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("gauntlet_l", cube(114, 26).addBox(1.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntlet_l2", cube(102, 37).addBox(4.0F, 3.5F, -2.0F, 1.0F, 5.0F, 4.0F), PartPose.rotation(0.0F, 0.0F, 0.1675516F));
                leftArm.addOrReplaceChild("gauntletstrap_l1", cube(84, 31).mirror().addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntletstrap_l2", cube(84, 31).mirror().addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
            }
            case LEGS -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8.0F, 4.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_l", cube(76, 44).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                PartDefinition rightLeg = root.getChild("right_leg");
                rightLeg.addOrReplaceChild("backpanel_r1", cube(0, 25).addBox(-3.0F, -0.5F, 2.5F, 5.0F, 7.0F, 1.0F), PartPose.rotation(0.0698132F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("backpanel_r2", cube(96, 14).addBox(-3.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                rightLeg.addOrReplaceChild("backpanel_r3", cube(116, 13).addBox(-3.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                rightLeg.addOrReplaceChild("backpanel_r4", cube(0, 25).mirror().addBox(-3.0F, -0.5F, -3.5F, 5.0F, 7.0F, 1.0F), PartPose.rotation(-0.0349066F, 0.0F, 0.0F));
                PartDefinition leftLeg = root.getChild("left_leg");
                leftLeg.addOrReplaceChild("backpanel_l1", cube(0, 25).addBox(-2.0F, -0.5F, 2.5F, 5.0F, 7.0F, 1.0F), PartPose.rotation(0.0698132F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("backpanel_l2", cube(96, 14).addBox(-2.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
                leftLeg.addOrReplaceChild("backpanel_l3", cube(116, 13).addBox(2.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
                leftLeg.addOrReplaceChild("backpanel_l4", cube(0, 25).addBox(-2.0F, -0.5F, -3.5F, 5.0F, 7.0F, 1.0F), PartPose.rotation(-0.0349066F, 0.0F, 0.0F));
            }
            default -> {}
        }
    }
}
