package thaumcraft.client.renderers.models.gear;

import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;


/** Port of 1.12.2 ModelKnightArmor: the plate armor of the Crimson Cult. */
public class ModelKnightArmor extends ModelCustomArmor {
    private final List<ModelPart> front1 = this.find("frontcloth1");
    private final List<ModelPart> front2 = this.find("frontcloth2");
    private final List<ModelPart> cloak1 = this.find("cloak1");
    private final List<ModelPart> cloak2 = this.find("cloak2");
    private final List<ModelPart> cloak3 = this.find("cloak3");

    public ModelKnightArmor(HumanoidModel<?> worn, EquipmentSlot slot) {
        super(worn, root -> shape(root, slot));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float right = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
        float forward = Math.min(right, -right);
        this.front1.forEach(part -> part.xRot = forward - 0.1047198F);
        this.front2.forEach(part -> part.xRot = forward - 0.3316126F);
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
                body.addOrReplaceChild("chestplate", cube(56, 45).addBox(-4.0F, 1.0F, -3.0F, 8.0F, 7.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("frontcloth1", cube(120, 39).addBox(0.0F, 0.0F, 0.0F, 6.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 11.0F, -3.5F, -0.1047198F, 0.0F, 0.0F));
                body.addOrReplaceChild("frontcloth2", cube(100, 37).addBox(0.0F, 7.5F, 1.8F, 6.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 11.0F, -3.5F, -0.3316126F, 0.0F, 0.0F));
                body.addOrReplaceChild("tabbard", cube(114, 52).addBox(-3.0F, 1.2F, -3.5F, 6.0F, 10.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("backplate", cube(36, 45).addBox(-4.0F, 1.0F, 2.0F, 8.0F, 11.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("cloak1", cube(0, 47).addBox(0.0F, 0.0F, 0.0F, 9.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 1.3F, 4.2F, 0.1396263F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak2", cube(0, 59).addBox(0.0F, 11.7F, -2.0F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 1.3F, 4.2F, 0.3069452F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak3", cube(0, 59).addBox(0.0F, 15.2F, -4.2F, 9.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 1.3F, 4.2F, 0.4465716F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak_at_l", cube(0, 43).addBox(2.5F, 1.0F, 2.0F, 2.0F, 1.0F, 3.0F), PartPose.rotation(0.1396263F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloak_at_r", cube(0, 43).addBox(-4.5F, 1.0F, 2.0F, 2.0F, 1.0F, 3.0F), PartPose.rotation(0.1396263F, 0.0F, 0.0F));
                PartDefinition rightArm = root.getChild("right_arm");
                rightArm.addOrReplaceChild("shoulder_r", cube(56, 35).addBox(-3.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("shoulder_r0", cube(0, 0).addBox(-4.3F, -1.5F, -3.0F, 3.0F, 5.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r1", cube(0, 19).addBox(-3.3F, 3.5F, -2.5F, 1.0F, 1.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("shoulder_r2", cube(0, 11).addBox(-2.3F, 3.5F, -3.0F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 4)));
                rightArm.addOrReplaceChild("gauntlet_r", cube(100, 26).addBox(-3.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntletstrap_r1", cube(84, 31).addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntletstrap_r2", cube(84, 31).addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                PartDefinition leftArm = root.getChild("left_arm");
                leftArm.addOrReplaceChild("shoulder_l", cube(56, 35).addBox(-1.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("shoulder_l0", cube(0, 0).addBox(1.3F, -1.5F, -3.0F, 3.0F, 5.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l1", cube(0, 19).mirror().addBox(2.3F, 3.5F, -2.5F, 1.0F, 1.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("shoulder_l2", cube(0, 11).addBox(1.3F, 3.5F, -3.0F, 1.0F, 2.0F, 6.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 4)));
                leftArm.addOrReplaceChild("gauntlet_l", cube(114, 26).addBox(1.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntletstrap_l1", cube(84, 31).mirror().addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntletstrap_l2", cube(84, 31).mirror().addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
            }
            case LEGS -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8.0F, 4.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_l", cube(76, 44).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                PartDefinition rightLeg = root.getChild("right_leg");
                rightLeg.addOrReplaceChild("sidepanel_r0", cube(96, 14).addBox(-3.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                rightLeg.addOrReplaceChild("sidepanel_r1", cube(96, 7).mirror().addBox(0.0F, 2.5F, -2.5F, 2.0F, 2.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                rightLeg.addOrReplaceChild("sidepanel_r2", cube(114, 5).mirror().addBox(-2.0F, 2.5F, -2.5F, 2.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                rightLeg.addOrReplaceChild("sidepanel_r3", cube(116, 13).addBox(-3.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.1396263F));
                PartDefinition leftLeg = root.getChild("left_leg");
                leftLeg.addOrReplaceChild("sidepanel_l0", cube(96, 14).addBox(-2.0F, -0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
                leftLeg.addOrReplaceChild("sidepanel_l1", cube(96, 7).addBox(-2.0F, 2.5F, -2.5F, 2.0F, 2.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
                leftLeg.addOrReplaceChild("sidepanel_l2", cube(114, 5).addBox(0.0F, 2.5F, -2.5F, 2.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
                leftLeg.addOrReplaceChild("sidepanel_l3", cube(116, 13).addBox(2.0F, 2.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.1396263F));
            }
            default -> {}
        }
    }
}
