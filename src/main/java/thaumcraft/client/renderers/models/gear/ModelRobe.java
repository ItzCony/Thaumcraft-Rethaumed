package thaumcraft.client.renderers.models.gear;

import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/** Port of 1.12.2 ModelRobe: the cloth of the leggings gives way to the legs. */
public class ModelRobe extends ModelCustomArmor {
    private final List<ModelPart> front1 = this.find("frontcloth_r1", "frontcloth_l1");
    private final List<ModelPart> front2 = this.find("frontcloth_r2", "frontcloth_l2");
    private final List<ModelPart> back1 = this.find("cloth_back_r1", "cloth_back_l1");
    private final List<ModelPart> back2 = this.find("cloth_back_r2", "cloth_back_l2", "cloth_back_r3", "cloth_back_l3");

    public ModelRobe(HumanoidModel<?> worn, EquipmentSlot slot) {
        super(worn, root -> shape(root, slot));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        float stride = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
        float forward = Math.min(stride, -stride);
        this.front1.forEach(part -> part.xRot = forward - 0.1047198F);
        this.front2.forEach(part -> part.xRot = forward - 0.3316126F);
        this.back1.forEach(part -> part.xRot = -forward + 0.1047198F);
        this.back2.forEach(part -> part.xRot = -forward + 0.2268928F);
    }

    private static void shape(PartDefinition root, EquipmentSlot slot) {
        switch (slot) {
            case HEAD -> {
                PartDefinition head = root.getChild("head");
                head.addOrReplaceChild("hood1", cube(16, 7).addBox(-4.5F, -9.0F, -4.6F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
                head.addOrReplaceChild("hood2", cube(52, 13).addBox(-4.0F, -9.7F, 2.0F, 8.0F, 9.0F, 3.0F), PartPose.rotation(-0.2268928F, 0.0F, 0.0F));
                head.addOrReplaceChild("hood3", cube(52, 14).addBox(-3.5F, -10.0F, 3.5F, 7.0F, 8.0F, 3.0F), PartPose.rotation(-0.3490659F, 0.0F, 0.0F));
                head.addOrReplaceChild("hood4", cube(53, 15).addBox(-3.0F, -10.7F, 3.5F, 6.0F, 7.0F, 3.0F), PartPose.rotation(-0.5759587F, 0.0F, 0.0F));
            }
            case CHEST -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(16, 55).addBox(-4.0F, 7.0F, -3.0F, 8.0F, 5.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_b", cube(16, 55).addBox(-4.0F, 7.0F, -4.0F, 8.0F, 5.0F, 1.0F), PartPose.rotation(0.0F, 3.141593F, 0.0F));
                body.addOrReplaceChild("mbelt_l", cube(16, 36).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(16, 36).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("chestplate", cube(16, 25).addBox(-4.0F, 1.0F, -3.0F, 8.0F, 6.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("chestthing", cube(56, 50).addBox(-2.5F, 1.0F, -4.0F, 5.0F, 7.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("scroll", cube(78, 25).addBox(-2.0F, 9.5F, 4.0F, 8.0F, 3.0F, 3.0F), PartPose.rotation(0.0F, 0.0F, 0.1919862F));
                body.addOrReplaceChild("backplate", cube(36, 45).addBox(-4.0F, 1.0F, 1.9F, 8.0F, 11.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("book", cube(81, 16).addBox(1.0F, 0.0F, 4.0F, 5.0F, 7.0F, 2.0F), PartPose.rotation(0.0F, 0.0F, 0.7679449F));
                body.addOrReplaceChild("clothchest_l", cube(108, 38).mirror().addBox(2.1F, 0.5F, -3.5F, 2.0F, 8.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("clothchest_r", cube(108, 38).addBox(-4.1F, 0.5F, -3.5F, 2.0F, 8.0F, 1.0F), PartPose.ZERO);
                PartDefinition rightArm = root.getChild("right_arm");
                rightArm.addOrReplaceChild("shoulder_r", cube(16, 45).mirror().addBox(-3.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("rarm1", cube(88, 39).addBox(-3.5F, 2.5F, -2.5F, 5.0F, 7.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("rarm2", cube(76, 32).addBox(-3.0F, 5.5F, 2.5F, 4.0F, 4.0F, 2.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("rarm3", cube(88, 32).addBox(-2.5F, 3.5F, 2.5F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("shoulderplate_top_r", cube(56, 25).addBox(-5.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r1", cube(56, 33).addBox(-4.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r2", cube(40, 33).addBox(-3.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r3", cube(40, 33).addBox(-2.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                PartDefinition leftArm = root.getChild("left_arm");
                leftArm.addOrReplaceChild("shoulder_l", cube(16, 45).addBox(-1.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("larm1", cube(88, 39).mirror().addBox(-1.5F, 2.5F, -2.5F, 5.0F, 7.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("larm2", cube(76, 32).addBox(-1.0F, 5.5F, 2.5F, 4.0F, 4.0F, 2.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("larm3", cube(88, 32).addBox(-0.5F, 3.5F, 2.5F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("shoulderplate_top_l", cube(56, 25).addBox(3.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l1", cube(56, 33).addBox(3.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l2", cube(40, 33).addBox(2.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l3", cube(40, 33).addBox(1.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
            }
            case LEGS -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(16, 55).addBox(-4.0F, 7.0F, -3.0F, 8.0F, 5.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_b", cube(16, 55).addBox(-4.0F, 7.0F, -4.0F, 8.0F, 5.0F, 1.0F), PartPose.rotation(0.0F, 3.141593F, 0.0F));
                body.addOrReplaceChild("mbelt_l", cube(16, 36).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(16, 36).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("frontcloth_r1", cube(108, 38).addBox(0.0F, 0.0F, 0.0F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 11.0F, -2.9F, -0.1047198F, 0.0F, 0.0F));
                body.addOrReplaceChild("frontcloth_r2", cube(108, 47).addBox(0.0F, 7.5F, 1.7F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 11.0F, -2.9F, -0.3316126F, 0.0F, 0.0F));
                body.addOrReplaceChild("frontcloth_l1", cube(108, 38).mirror().addBox(0.0F, 0.0F, 0.0F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, -2.9F, -0.1047198F, 0.0F, 0.0F));
                body.addOrReplaceChild("frontcloth_l2", cube(108, 47).mirror().addBox(0.0F, 7.5F, 1.7F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, -2.9F, -0.3316126F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_r1", cube(118, 16).mirror().addBox(0.0F, 0.0F, 0.0F, 4.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 11.5F, 2.9F, 0.1047198F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_r2", cube(123, 9).addBox(0.0F, 7.8F, -0.9F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 11.5F, 2.9F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_r3", cube(120, 12).mirror().addBox(1.0F, 7.8F, -0.9F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 11.5F, 2.9F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_l1", cube(118, 16).addBox(0.0F, 0.0F, 0.0F, 4.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.5F, 2.9F, 0.1047198F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_l2", cube(123, 9).mirror().addBox(3.0F, 7.8F, -0.9F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.5F, 2.9F, 0.2268928F, 0.0F, 0.0F));
                body.addOrReplaceChild("cloth_back_l3", cube(120, 12).addBox(0.0F, 7.8F, -0.9F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.5F, 2.9F, 0.2268928F, 0.0F, 0.0F));
                PartDefinition rightLeg = root.getChild("right_leg");
                rightLeg.addOrReplaceChild("legpanel_r4", cube(76, 38).addBox(-3.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r5", cube(76, 42).addBox(-3.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r6", cube(82, 38).addBox(-3.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("sidepanel_r1", cube(116, 25).addBox(-2.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightLeg.addOrReplaceChild("sidecloth_r1", cube(116, 42).addBox(-2.5F, 0.5F, -2.5F, 1.0F, 5.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.122173F));
                rightLeg.addOrReplaceChild("sidecloth_r2", cube(116, 34).addBox(-1.5F, 5.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.296706F));
                rightLeg.addOrReplaceChild("sidecloth_r3", cube(116, 1).addBox(0.4F, 8.4F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 6)));
                PartDefinition leftLeg = root.getChild("left_leg");
                leftLeg.addOrReplaceChild("legpanel_l4", cube(76, 38).mirror().addBox(1.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l5", cube(76, 42).mirror().addBox(1.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l6", cube(82, 38).mirror().addBox(1.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("sidepanel_l1", cube(116, 25).addBox(1.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftLeg.addOrReplaceChild("sidecloth_l1", cube(116, 42).addBox(1.5F, 0.5F, -2.5F, 1.0F, 5.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.122173F));
                leftLeg.addOrReplaceChild("sidecloth_l2", cube(116, 34).addBox(0.5F, 5.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.296706F));
                leftLeg.addOrReplaceChild("sidecloth_l3", cube(116, 1).addBox(-1.4F, 8.4F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 6)));
                leftLeg.addOrReplaceChild("focipouch", cube(100, 20).addBox(3.5F, 0.5F, -2.5F, 3.0F, 6.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.122173F));
            }
            default -> {}
        }
    }
}
