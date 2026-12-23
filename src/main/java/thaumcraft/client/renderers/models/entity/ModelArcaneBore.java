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

/** Port of 1.12.2 ModelArcaneBore. */
public class ModelArcaneBore extends EntityModel<ModelArcaneBore.State> {
    public static class State extends LivingEntityRenderState {
        public boolean digging;
        public float eyeHeight;
        /** How far the beam has turned, in degrees. */
        public float beamTurn;
    }

    private final ModelPart base;

    public ModelArcaneBore() {
        super(bake());
        this.base = this.root.getChild("base");
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        this.base.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.base.xRot = state.xRot * Mth.DEG_TO_RAD;
    }

    private static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("leg2", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 1.570796F, 0.0F));
        root.addOrReplaceChild("tripod", cube(13, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("leg3", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 3.141593F, 0.0F));
        root.addOrReplaceChild("leg4", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 4.712389F, 0.0F));
        root.addOrReplaceChild("leg1", cube(20, 10).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5235988F, 0.0F, 0.0F));
        PartDefinition base = root.addOrReplaceChild("base", cube(32, 0).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 13.0F, 0.0F));
        base.addOrReplaceChild("crystal", cube(32, 25).addBox(-1.0F, -4.0F, 5.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        base.addOrReplaceChild("dome", cube(44, 16).addBox(-2.0F, -5.0F, 4.0F, 4.0F, 4.0F, 4.0F), PartPose.ZERO);
        base.addOrReplaceChild("domebase", cube(32, 19).addBox(-2.0F, -5.0F, 3.0F, 4.0F, 4.0F, 1.0F), PartPose.ZERO);
        base.addOrReplaceChild("magbase", cube(0, 18).addBox(-1.0F, -4.0F, -6.0F, 2.0F, 2.0F, 3.0F), PartPose.ZERO);
        base.addOrReplaceChild("tip", cube(0, 9).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, -6.0F, -1.570796F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }
}
