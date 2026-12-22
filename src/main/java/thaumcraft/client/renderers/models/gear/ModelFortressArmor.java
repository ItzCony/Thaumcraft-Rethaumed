package thaumcraft.client.renderers.models.gear;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ModelFortressArmor. The more of the set is worn, the more there is to see of it. */
public class ModelFortressArmor extends ModelCustomArmor {
    private static final String[] WITH_TWO = {
            "book", "flap_l", "flap_r", "shoulderplate_ltop", "shoulderplate_l1", "shoulderplate_rtop", "shoulderplate_r1",
            "sidepanel_r2", "sidepanel_l2"};
    private static final String[] WITH_THREE = {
            "scroll", "ornament_l", "ornament_l2", "ornament_r", "ornament_r2", "gemornament", "gem", "shoulderplate_l2",
            "shoulderplate_l3", "shoulderplate_r2", "shoulderplate_r3", "sidepanel_r3", "sidepanel_l3"};

    private final List<ModelPart> withTwo = this.find(WITH_TWO);
    private final List<ModelPart> withThree = this.find(WITH_THREE);
    private final List<ModelPart> goggles = this.find("goggles");
    private final List<ModelPart> masks = this.find("mask0", "mask1", "mask2");

    public ModelFortressArmor(HumanoidModel<?> worn, EquipmentSlot slot) {
        super(worn, root -> shape(root, slot));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        long pieces = Stream.of(state.headEquipment, state.chestEquipment, state.legsEquipment)
                .filter(stack -> stack.getItem() instanceof ItemFortressArmor).count();
        this.withTwo.forEach(part -> part.visible = pieces >= 2);
        this.withThree.forEach(part -> part.visible = pieces >= 3);
        ItemStack helmet = state.headEquipment;
        this.goggles.forEach(part -> part.visible = helmet.has(ModDataComponents.GOGGLES.get()));
        int mask = helmet.getOrDefault(ModDataComponents.MASK.get(), -1);
        for (int i = 0; i < this.masks.size(); i++) {
            this.masks.get(i).visible = i == mask;
        }
    }

    private static void shape(PartDefinition root, EquipmentSlot slot) {
        switch (slot) {
            case HEAD -> {
                PartDefinition head = root.getChild("head");
                head.addOrReplaceChild("ornament_l", cube(78, 8).mirror().addBox(1.5F, -9.0F, -6.5F, 2.0F, 2.0F, 1.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("ornament_l2", cube(78, 8).mirror().addBox(3.5F, -10.0F, -6.5F, 1.0F, 2.0F, 1.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("ornament_r", cube(78, 8).addBox(-3.5F, -9.0F, -6.5F, 2.0F, 2.0F, 1.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("ornament_r2", cube(78, 8).addBox(-4.5F, -10.0F, -6.5F, 1.0F, 2.0F, 1.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("helmet", cube(41, 8).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 4.0F, 9.0F), PartPose.ZERO);
                head.addOrReplaceChild("helmet_r", cube(21, 13).addBox(-6.5F, -3.0F, -4.5F, 1.0F, 5.0F, 9.0F), PartPose.rotation(0.0F, 0.0F, (float) (Math.PI / 6)));
                head.addOrReplaceChild("helmet_l", cube(21, 13).mirror().addBox(5.5F, -3.0F, -4.5F, 1.0F, 5.0F, 9.0F), PartPose.rotation(0.0F, 0.0F, (float) (-Math.PI / 6)));
                head.addOrReplaceChild("helmet_b", cube(41, 21).addBox(-4.5F, -3.0F, 5.5F, 9.0F, 5.0F, 1.0F), PartPose.rotation((float) (Math.PI / 6), 0.0F, 0.0F));
                head.addOrReplaceChild("capsthingy", cube(21, 0).addBox(-4.5F, -6.0F, -6.5F, 9.0F, 1.0F, 2.0F), PartPose.ZERO);
                head.addOrReplaceChild("flap_r", cube(59, 10).addBox(-10.0F, -2.0F, -1.0F, 3.0F, 3.0F, 1.0F), PartPose.rotation(0.0F, (float) (-Math.PI / 6), (float) (Math.PI / 6)));
                head.addOrReplaceChild("flap_l", cube(59, 10).mirror().addBox(7.0F, -2.0F, -1.0F, 3.0F, 3.0F, 1.0F), PartPose.rotation(0.0F, (float) (Math.PI / 6), (float) (-Math.PI / 6)));
                head.addOrReplaceChild("gemornament", cube(68, 11).addBox(-1.5F, -9.0F, -7.0F, 3.0F, 3.0F, 2.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("gem", cube(72, 8).addBox(-1.0F, -8.5F, -7.5F, 2.0F, 2.0F, 1.0F), PartPose.rotation(-0.1396263F, 0.0F, 0.0F));
                head.addOrReplaceChild("goggles", cube(100, 18).addBox(-4.5F, -5.0F, -4.25F, 9.0F, 5.0F, 1.0F), PartPose.ZERO);
                head.addOrReplaceChild("mask0", cube(52, 2).addBox(-4.5F, -5.0F, -4.6F, 9.0F, 5.0F, 1.0F), PartPose.ZERO);
                head.addOrReplaceChild("mask1", cube(76, 2).addBox(-4.5F, -5.0F, -4.6F, 9.0F, 5.0F, 1.0F), PartPose.ZERO);
                head.addOrReplaceChild("mask2", cube(100, 2).addBox(-4.5F, -5.0F, -4.6F, 9.0F, 5.0F, 1.0F), PartPose.ZERO);
            }
            case CHEST -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("belt_r", cube(76, 44).addBox(-5.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("belt_l", cube(76, 44).addBox(4.0F, 4.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("chestplate", cube(56, 45).addBox(-4.0F, 1.0F, -4.0F, 8.0F, 7.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("scroll", cube(34, 27).addBox(-2.0F, 9.5F, 4.0F, 8.0F, 3.0F, 3.0F), PartPose.rotation(0.0F, 0.0F, 0.1919862F));
                body.addOrReplaceChild("backplate", cube(36, 45).addBox(-4.0F, 1.0F, 2.0F, 8.0F, 11.0F, 2.0F), PartPose.ZERO);
                body.addOrReplaceChild("book", cube(100, 8).addBox(1.0F, -0.3F, 4.0F, 5.0F, 7.0F, 2.0F), PartPose.rotation(0.0F, 0.0F, 0.7679449F));
                PartDefinition rightArm = root.getChild("right_arm");
                rightArm.addOrReplaceChild("shoulder_r", cube(56, 35).addBox(-3.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntlet_r", cube(100, 26).addBox(-3.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntletstrap_r1", cube(84, 31).addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("gauntletstrap_r2", cube(84, 31).addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                rightArm.addOrReplaceChild("shoulderplate_rtop", cube(110, 37).addBox(-5.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r1", cube(110, 45).addBox(-4.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r2", cube(94, 45).addBox(-3.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightArm.addOrReplaceChild("shoulderplate_r3", cube(94, 45).addBox(-2.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                PartDefinition leftArm = root.getChild("left_arm");
                leftArm.addOrReplaceChild("shoulder_l", cube(56, 35).mirror().addBox(-1.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntlet_l", cube(114, 26).addBox(1.5F, 3.5F, -2.5F, 2.0F, 6.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntletstrapl1", cube(84, 31).mirror().addBox(-1.5F, 3.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("gauntletstrap_l2", cube(84, 31).mirror().addBox(-1.5F, 6.5F, -2.5F, 3.0F, 1.0F, 5.0F), PartPose.ZERO);
                leftArm.addOrReplaceChild("shoulderplate_ltop", cube(110, 37).mirror().addBox(3.5F, -2.5F, -3.5F, 2.0F, 1.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l1", cube(110, 45).mirror().addBox(3.5F, -1.5F, -3.5F, 1.0F, 4.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l2", cube(94, 45).mirror().addBox(2.5F, 1.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftArm.addOrReplaceChild("shoulderplate_l3", cube(94, 45).mirror().addBox(1.5F, 3.5F, -3.5F, 1.0F, 3.0F, 7.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
            }
            case LEGS -> {
                PartDefinition body = root.getChild("body");
                body.addOrReplaceChild("mbelt", cube(56, 55).addBox(-4.0F, 8.0F, -3.0F, 8.0F, 4.0F, 1.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_l", cube(76, 44).addBox(4.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                body.addOrReplaceChild("mbelt_r", cube(76, 44).addBox(-5.0F, 8.0F, -3.0F, 1.0F, 3.0F, 6.0F), PartPose.ZERO);
                PartDefinition rightLeg = root.getChild("right_leg");
                rightLeg.addOrReplaceChild("legpanel_r1", cube(0, 51).addBox(-1.0F, 0.5F, -3.5F, 3.0F, 4.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r2", cube(8, 51).addBox(-1.0F, 3.5F, -2.5F, 3.0F, 4.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r3", cube(0, 56).addBox(-1.0F, 6.5F, -1.5F, 3.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r4", cube(0, 43).addBox(-3.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r5", cube(0, 47).addBox(-3.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("legpanel_r6", cube(6, 43).addBox(-3.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("sidepanel_r1", cube(0, 22).addBox(-2.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightLeg.addOrReplaceChild("sidepanel_r2", cube(0, 31).addBox(-1.5F, 3.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightLeg.addOrReplaceChild("sidepanel_r3", cube(12, 31).addBox(-0.5F, 5.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, 0.4363323F));
                rightLeg.addOrReplaceChild("backpanel_r1", cube(0, 18).addBox(-3.0F, 0.5F, 2.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("backpanel_r2", cube(0, 18).addBox(-3.0F, 2.5F, 1.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
                rightLeg.addOrReplaceChild("backpanel_r3", cube(0, 18).addBox(-3.0F, 4.5F, 0.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
                PartDefinition leftLeg = root.getChild("left_leg");
                leftLeg.addOrReplaceChild("backpanel_l3", cube(0, 18).mirror().addBox(-2.0F, 4.5F, 0.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l1", cube(0, 51).mirror().addBox(-2.0F, 0.5F, -3.5F, 3.0F, 4.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l2", cube(8, 51).mirror().addBox(-2.0F, 3.5F, -2.5F, 3.0F, 4.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l3", cube(0, 56).mirror().addBox(-2.0F, 6.5F, -1.5F, 3.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l4", cube(0, 43).mirror().addBox(1.0F, 0.5F, -3.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l5", cube(0, 47).mirror().addBox(1.0F, 2.5F, -2.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("legpanel_l6", cube(6, 43).mirror().addBox(1.0F, 4.5F, -1.5F, 2.0F, 3.0F, 1.0F), PartPose.rotation(-0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("sidepanel_l1", cube(0, 22).mirror().addBox(1.5F, 0.5F, -2.5F, 1.0F, 4.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftLeg.addOrReplaceChild("sidepanel_l2", cube(0, 31).mirror().addBox(0.5F, 3.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftLeg.addOrReplaceChild("sidepanel_l3", cube(12, 31).mirror().addBox(-0.5F, 5.5F, -2.5F, 1.0F, 3.0F, 5.0F), PartPose.rotation(0.0F, 0.0F, -0.4363323F));
                leftLeg.addOrReplaceChild("backpanel_l1", cube(0, 18).mirror().addBox(-2.0F, 0.5F, 2.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
                leftLeg.addOrReplaceChild("backpanel_l2", cube(0, 18).mirror().addBox(-2.0F, 2.5F, 1.5F, 5.0F, 3.0F, 1.0F), PartPose.rotation(0.4363323F, 0.0F, 0.0F));
            }
            default -> {}
        }
    }
}
