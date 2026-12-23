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

/** Port of 1.12.2 ModelCrossbow: the crossbow on its tripod. */
public class ModelCrossbow extends EntityModel<ModelCrossbow.State> {
    public static class State extends LivingEntityRenderState {
        /** How far it is with a shot and with loading, from 0 to 1. */
        public float swing;
        public float load;
        public boolean inCart;
    }

    private final ModelPart crossbow;
    private final ModelPart crossl1;
    private final ModelPart crossl2;
    private final ModelPart crossl3;
    private final ModelPart crossr1;
    private final ModelPart crossr2;
    private final ModelPart crossr3;
    private final ModelPart loadbarcross;
    private final ModelPart loadbarl;
    private final ModelPart loadbarr;
    private final ModelPart leg1;
    private final ModelPart leg2;
    private final ModelPart leg3;
    private final ModelPart leg4;

    public ModelCrossbow() {
        super(bake());
        this.crossbow = this.root.getChild("crossbow");
        this.crossl1 = this.crossbow.getChild("crossl1");
        this.crossl2 = this.crossbow.getChild("crossl2");
        this.crossl3 = this.crossbow.getChild("crossl3");
        this.crossr1 = this.crossbow.getChild("crossr1");
        this.crossr2 = this.crossbow.getChild("crossr2");
        this.crossr3 = this.crossbow.getChild("crossr3");
        this.loadbarcross = this.crossbow.getChild("loadbarcross");
        this.loadbarl = this.crossbow.getChild("loadbarl");
        this.loadbarr = this.crossbow.getChild("loadbarr");
        this.leg1 = this.root.getChild("leg1");
        this.leg2 = this.root.getChild("leg2");
        this.leg3 = this.root.getChild("leg3");
        this.leg4 = this.root.getChild("leg4");
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.crossbow.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.crossbow.xRot = state.xRot * Mth.DEG_TO_RAD;
        float bow = -0.2F + Mth.sin(Mth.sqrt(state.swing) * Mth.TWO_PI) * 0.2F;
        for (ModelPart left : List.of(this.crossl1, this.crossl2, this.crossl3)) {
            left.yRot = bow;
        }
        for (ModelPart right : List.of(this.crossr1, this.crossr2, this.crossr3)) {
            right.yRot = -bow;
        }
        for (ModelPart loader : List.of(this.loadbarcross, this.loadbarl, this.loadbarr)) {
            loader.xRot = -0.5F + Mth.sin(Mth.sqrt(state.load) * Mth.TWO_PI) * 0.5F;
        }
        for (ModelPart leg : List.of(this.leg1, this.leg2, this.leg3, this.leg4)) {
            leg.y -= state.inCart ? 8.0F : 0.0F;
            leg.xRot = state.inCart ? 0.1F : 0.5F;
        }
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition crossbow = root.addOrReplaceChild("crossbow", cube(28, 14).addBox(-2.0F, 0.0F, -7.0F, 4.0F, 2.0F, 14.0F),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        crossbow.addOrReplaceChild("ammobox", cube(38, 0).addBox(-2.0F, -5.0F, -6.0F, 4.0F, 5.0F, 9.0F), PartPose.ZERO);
        crossbow.addOrReplaceChild("barrel", cube(20, 28).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        crossbow.addOrReplaceChild("basebarcross", cube(0, 13).addBox(-2.0F, 0.5F, 10.0F, 4.0F, 1.0F, 1.0F), PartPose.ZERO);
        crossbow.addOrReplaceChild("basebarr", cube(40, 23).addBox(-1.0F, 0.0F, 7.0F, 1.0F, 2.0F, 5.0F), PartPose.rotation(0.0F, -0.1396263F, 0.0F));
        crossbow.addOrReplaceChild("basebarl", cube(40, 23).addBox(0.0F, 0.0F, 7.0F, 1.0F, 2.0F, 5.0F), PartPose.rotation(0.0F, 0.1396263F, 0.0F));
        crossbow.addOrReplaceChild("loadbarcross", cube(0, 13).addBox(-2.0F, -8.5F, -0.5F, 4.0F, 1.0F, 1.0F), PartPose.rotation(-0.5585054F, 0.0F, 0.0F));
        crossbow.addOrReplaceChild("loadbarl", cube(0, 15).addBox(2.0F, -9.0F, -1.0F, 1.0F, 11.0F, 2.0F), PartPose.rotation(-0.5585054F, 0.0F, 0.0F));
        crossbow.addOrReplaceChild("loadbarr", cube(0, 15).addBox(-3.0F, -9.0F, -1.0F, 1.0F, 11.0F, 2.0F), PartPose.rotation(-0.5585054F, 0.0F, 0.0F));
        crossbow.addOrReplaceChild("crossl1", cube(0, 0).addBox(0.0F, 0.0F, -6.0F, 5.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, -0.2443461F, 0.0F));
        crossbow.addOrReplaceChild("crossl2", cube(0, 0).addBox(4.0F, 0.0F, -5.0F, 3.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, -0.2443461F, 0.0F));
        crossbow.addOrReplaceChild("crossl3", cube(0, 0).addBox(6.0F, 0.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, -0.2443461F, 0.0F));
        crossbow.addOrReplaceChild("crossr1", cube(0, 0).addBox(-5.0F, 0.0F, -6.0F, 5.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, 0.2443461F, 0.0F));
        crossbow.addOrReplaceChild("crossr2", cube(0, 0).addBox(-7.0F, 0.0F, -5.0F, 3.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, 0.2443461F, 0.0F));
        crossbow.addOrReplaceChild("crossr3", cube(0, 0).addBox(-8.0F, 0.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.rotation(0.0F, 0.2443461F, 0.0F));
        root.addOrReplaceChild("leg2", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 1.570796F, 0.0F));
        root.addOrReplaceChild("tripod", cube(13, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("leg3", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 3.141593F, 0.0F));
        root.addOrReplaceChild("leg4", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 4.712389F, 0.0F));
        root.addOrReplaceChild("leg1", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }
}
