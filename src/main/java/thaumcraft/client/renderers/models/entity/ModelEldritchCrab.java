package thaumcraft.client.renderers.models.entity;

import java.util.List;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** Port of 1.12.2 ModelEldritchCrab. */
public class ModelEldritchCrab extends EntityModel<ModelEldritchCrab.State> {
    public static class State extends LivingEntityRenderState {
        public boolean helm;
    }

    private final ModelPart tailHelm;
    private final ModelPart tailBare;
    private final ModelPart rclaw1;
    private final ModelPart lclaw1;
    private final ModelPart rclaw2;
    private final ModelPart lclaw2;
    private final List<ModelPart> rearRight;
    private final List<ModelPart> frontRight;
    private final List<ModelPart> rearLeft;
    private final List<ModelPart> frontLeft;

    public ModelEldritchCrab() {
        super(bake());
        this.tailHelm = this.root.getChild("tail_helm");
        this.tailBare = this.root.getChild("tail_bare");
        this.rclaw1 = this.root.getChild("rclaw1");
        this.lclaw1 = this.root.getChild("lclaw1");
        this.rclaw2 = this.root.getChild("rclaw2");
        this.lclaw2 = this.root.getChild("lclaw2");
        this.rearRight = List.of(this.root.getChild("rrleg0"), this.root.getChild("rrleg1"));
        this.frontRight = List.of(this.root.getChild("rfleg0"), this.root.getChild("rfleg1"));
        this.rearLeft = List.of(this.root.getChild("lrleg0"), this.root.getChild("lrleg1"));
        this.frontLeft = List.of(this.root.getChild("lfleg0"), this.root.getChild("lfleg1"));
    }

    private static void swing(List<ModelPart> legs, float by) {
        for (ModelPart leg : legs) {
            leg.yRot += by;
            leg.zRot += by;
        }
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.tailHelm.visible = state.helm;
        this.tailBare.visible = !state.helm;
        float speed = state.walkAnimationSpeed;
        float step = -Mth.cos(state.walkAnimationPos * 0.6662F * 2.0F) * 0.4F * speed;
        swing(this.rearRight, step);
        swing(this.rearLeft, -step);
        swing(this.frontRight, -step);
        swing(this.frontLeft, step);
        float wag = Mth.cos(state.walkAnimationPos * 0.6662F) * speed * 0.125F;
        this.tailBare.yRot = this.tailHelm.yRot = wag * 2.0F;
        this.tailBare.zRot = this.tailHelm.zRot = wag;
        int time = (int) state.ageInTicks;
        this.rclaw2.xRot = 0.3141593F - Mth.sin(time / 4.0F) * 0.25F;
        this.lclaw2.xRot = 0.3141593F + Mth.sin(time / 4.1F) * 0.25F;
        this.rclaw1.xRot = Mth.sin(time / 4.0F) * 0.125F;
        this.lclaw1.xRot = -Mth.sin(time / 4.1F) * 0.125F;
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("tail_helm", cube(0, 0).addBox(-4.5F, -4.5F, -0.4F, 9.0F, 9.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.1047198F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail_bare", cube(64, 0).addBox(-4.0F, -4.0F, -0.4F, 8.0F, 8.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.1047198F, 0.0F, 0.0F));
        root.addOrReplaceChild("rfleg1", cube(36, 4).addBox(-5.0F, 1.0F, -1.066667F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, 20.0F, -3.5F, 0.0F, -0.2094395F, 0.4363323F));
        root.addOrReplaceChild("rclaw1", cube(0, 47).addBox(-2.0F, -1.0F, -5.066667F, 4.0F, 3.0F, 5.0F), PartPose.offset(-6.0F, 15.5F, -10.0F));
        root.addOrReplaceChild("head1", cube(0, 38).addBox(-2.0F, -1.5F, -9.066667F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        root.addOrReplaceChild("rclaw0", cube(0, 55).addBox(-2.0F, -2.5F, -3.066667F, 4.0F, 5.0F, 3.0F), PartPose.offset(-6.0F, 17.0F, -7.0F));
        root.addOrReplaceChild("rclaw2", cube(14, 54).addBox(-1.5F, -1.0F, -4.066667F, 3.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-6.0F, 18.5F, -10.0F, 0.3141593F, 0.0F, 0.0F));
        root.addOrReplaceChild("lclaw2", cube(14, 54).addBox(-1.5F, -1.0F, -4.066667F, 3.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(6.0F, 18.5F, -10.0F, 0.3141593F, 0.0F, 0.0F));
        root.addOrReplaceChild("lclaw1", cube(0, 47).mirror().addBox(-2.0F, -1.0F, -5.066667F, 4.0F, 3.0F, 5.0F), PartPose.offset(6.0F, 15.5F, -10.0F));
        root.addOrReplaceChild("rarm", cube(44, 4).addBox(-1.0F, -1.0F, -5.066667F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(-3.0F, 17.0F, -4.0F, 0.0F, 0.7504916F, 0.0F));
        root.addOrReplaceChild("torso", cube(0, 18).addBox(-3.5F, -3.5F, -6.066667F, 7.0F, 7.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0523599F, 0.0F, 0.0F));
        root.addOrReplaceChild("rrleg1", cube(36, 4).addBox(-4.5F, 1.0F, -0.9F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, 20.0F, -1.5F, 0.0F, 0.2094395F, 0.4363323F));
        root.addOrReplaceChild("head0", cube(0, 31).addBox(-2.5F, -2.0F, -8.066667F, 5.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        root.addOrReplaceChild("lrleg1", cube(36, 4).addBox(2.5F, 1.0F, -0.9F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(4.0F, 20.0F, -1.5F, 0.0F, -0.2094395F, -0.4363323F));
        root.addOrReplaceChild("lfleg1", cube(36, 4).addBox(3.0F, 1.0F, -1.066667F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(4.0F, 20.0F, -3.5F, 0.0F, 0.2094395F, -0.4363323F));
        root.addOrReplaceChild("rrleg0", cube(36, 0).addBox(-4.5F, -1.0F, -0.9F, 6.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, 20.0F, -1.5F, 0.0F, 0.2094395F, 0.4363323F));
        root.addOrReplaceChild("rfleg0", cube(36, 0).addBox(-5.0F, -1.0F, -1.066667F, 6.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, 20.0F, -3.5F, 0.0F, -0.2094395F, 0.4363323F));
        root.addOrReplaceChild("lfleg0", cube(36, 0).addBox(-1.0F, -1.0F, -1.066667F, 6.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(4.0F, 20.0F, -3.5F, 0.0F, 0.2094395F, -0.4363323F));
        root.addOrReplaceChild("lrleg0", cube(36, 0).addBox(-1.5F, -1.0F, -0.9F, 6.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(4.0F, 20.0F, -1.5F, 0.0F, -0.2094395F, -0.4363323F));
        root.addOrReplaceChild("lclaw0", cube(0, 55).mirror().addBox(-2.0F, -2.5F, -3.066667F, 4.0F, 5.0F, 3.0F), PartPose.offset(6.0F, 17.0F, -7.0F));
        root.addOrReplaceChild("larm", cube(44, 4).addBox(-1.0F, -1.0F, -4.066667F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(4.0F, 17.0F, -5.0F, 0.0F, -0.7504916F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }
}
