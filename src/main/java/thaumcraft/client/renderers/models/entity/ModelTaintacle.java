package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/** Port of 1.12.2 ModelTaintacle: a chain of blocks, each smaller than the one before, with a thick end. */
public class ModelTaintacle extends EntityModel<TaintRenderState> {
    private static final float SHRINK = 0.88F;
    private final ModelPart[] tents;

    public ModelTaintacle(int length) {
        super(bake(length), RenderTypes::entityTranslucent);
        this.tents = new ModelPart[length - 1];
        ModelPart part = this.root.getChild("tentacle");
        for (int k = 0; k < this.tents.length; k++) {
            part = part.getChild("tent" + k);
            this.tents[k] = part;
        }
    }

    private static ModelPart bake(int length) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot().addOrReplaceChild("tentacle", cube(0, 8), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartPose next = PartPose.offset(0.0F, -8.0F * SHRINK, 0.0F).withScale(SHRINK);
        for (int k = 0; k < length - 1; k++) {
            part = part.addOrReplaceChild("tent" + k, cube(16, 8), next);
        }
        part.addOrReplaceChild("orb", cube(56, 4), next);
        part.addOrReplaceChild("end", cube(32, 12), next);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static CubeListBuilder cube(int v, int size) {
        return CubeListBuilder.create().texOffs(0, v).addBox(-size / 2.0F, -size / 2.0F, -size / 2.0F, size, size, size);
    }

    @Override
    public void setupAnim(TaintRenderState state) {
        super.setupAnim(state);
        float height = state.boundingBoxHeight;
        this.root.y = 16.0F * ((height == 3.0F ? 0.6F : 1.2F) + state.sunk());
        this.root.xScale = this.root.yScale = this.root.zScale = height / 3.0F;
        float mod = 0.0125F;
        float haste = state.swing > 1.0F ? 3.0F : 1.0F - mod;
        float flail = state.swing + (state.hurtTime > 0 ? mod : -mod);
        for (int k = 0; k < this.tents.length; k++) {
            this.tents[k].xRot = 0.15F * flail * Mth.sin(state.ageInTicks * 0.1F * haste - k / 2.0F);
            this.tents[k].zRot = 0.1F / flail * Mth.sin(state.ageInTicks * 0.15F - k / 2.0F);
        }
    }
}
