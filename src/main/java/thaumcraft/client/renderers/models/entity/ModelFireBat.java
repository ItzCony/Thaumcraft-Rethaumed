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

/** Port of 1.12.2 ModelFireBat, the bat of vanilla from before 1.20.3. */
public class ModelFireBat extends EntityModel<ModelFireBat.State> {
    public static class State extends LivingEntityRenderState {
        public boolean hanging;
    }

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart outerRightWing;
    private final ModelPart outerLeftWing;

    public ModelFireBat() {
        super(bake());
        this.head = this.root.getChild("head");
        this.body = this.root.getChild("body");
        this.rightWing = this.body.getChild("right_wing");
        this.leftWing = this.body.getChild("left_wing");
        this.outerRightWing = this.rightWing.getChild("outer");
        this.outerLeftWing = this.leftWing.getChild("outer");
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(24, 0).addBox(-4.0F, -6.0F, -2.0F, 3.0F, 4.0F, 1.0F).mirror().addBox(1.0F, -6.0F, -2.0F, 3.0F, 4.0F, 1.0F), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 12.0F, 6.0F)
                .texOffs(0, 34).addBox(-5.0F, 16.0F, 0.0F, 10.0F, 6.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(42, 0).addBox(-12.0F, 1.0F, 1.5F, 10.0F, 16.0F, 1.0F), PartPose.ZERO)
                .addOrReplaceChild("outer", CubeListBuilder.create().texOffs(24, 16).addBox(-8.0F, 1.0F, 0.0F, 8.0F, 12.0F, 1.0F), PartPose.offset(-12.0F, 1.0F, 1.5F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(42, 0).mirror().addBox(2.0F, 1.0F, 1.5F, 10.0F, 16.0F, 1.0F), PartPose.ZERO)
                .addOrReplaceChild("outer", CubeListBuilder.create().texOffs(24, 16).mirror().addBox(0.0F, 1.0F, 0.0F, 8.0F, 12.0F, 1.0F), PartPose.offset(12.0F, 1.0F, 1.5F));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        if (state.hanging) {
            this.head.yRot = Mth.PI - this.head.yRot;
            this.head.zRot = Mth.PI;
            this.head.setPos(0.0F, -2.0F, 0.0F);
            this.rightWing.setPos(-3.0F, 0.0F, 3.0F);
            this.leftWing.setPos(3.0F, 0.0F, 3.0F);
            this.body.xRot = Mth.PI;
            this.rightWing.xRot = -Mth.PI / 20.0F;
            this.rightWing.yRot = -Mth.PI * 2.0F / 5.0F;
            this.outerRightWing.yRot = -1.7278761F;
            this.leftWing.xRot = this.rightWing.xRot;
        } else {
            this.body.xRot = Mth.PI / 4.0F + Mth.cos(state.ageInTicks * 0.1F) * 0.15F;
            this.rightWing.yRot = Mth.cos(state.ageInTicks * 1.3F) * Mth.PI * 0.25F;
            this.outerRightWing.yRot = this.rightWing.yRot * 0.5F;
        }
        this.leftWing.yRot = -this.rightWing.yRot;
        this.outerLeftWing.yRot = -this.outerRightWing.yRot;
    }
}
