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

/** Port of 1.12.2 ModelTaintSeed and ModelRendererTaintSeed: a stalk through which something is pumped up. */
public class ModelTaintSeed extends EntityModel<TaintRenderState> {
    private static final int LENGTH = 7;
    private final ModelPart[] tents = new ModelPart[LENGTH];
    /** Each only makes the next part larger, before that is turned. */
    private final ModelPart[] swells = new ModelPart[LENGTH];

    public ModelTaintSeed() {
        super(bake(), RenderTypes::entityTranslucent);
        ModelPart part = this.root.getChild("tentacle");
        for (int k = 0; k < LENGTH; k++) {
            this.swells[k] = part.getChild("swell" + k);
            part = this.tents[k] = this.swells[k].getChild("tent" + k);
        }
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot().addOrReplaceChild("tentacle", ModelTaintacle.cube(0, 8), PartPose.offset(0.0F, 12.0F, 0.0F));
        for (int k = 0; k < LENGTH; k++) {
            part = part.addOrReplaceChild("swell" + k, CubeListBuilder.create(), PartPose.ZERO)
                    .addOrReplaceChild("tent" + k, k < 4 ? ModelTaintacle.cube(16, 8) : ModelTaintacle.cube(k == 4 ? 48 : 56, 4),
                            PartPose.offset(0.0F, k <= 4 ? -8.0F : -4.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    @Override
    public void setupAnim(TaintRenderState state) {
        super.setupAnim(state);
        float height = state.boundingBoxHeight;
        this.root.y = 16.0F * (1.2F + state.sunk());
        this.root.xScale = this.root.yScale = this.root.zScale = height / 2.0F;
        float mod = 0.0125F;
        float hurt = state.hurtTime / 200.0F;
        float flail = (0.1F + (hurt > 0.0F ? mod : -mod)) * 3.0F;
        for (int k = 0; k < LENGTH; k++) {
            this.tents[k].xRot = 0.1F / flail * Mth.sin(state.ageInTicks * 0.06F - k / 2.0F) / 5.0F + hurt + state.swing;
            this.tents[k].zRot = 0.1F / flail * Mth.sin(state.ageInTicks * 0.05F - k / 2.0F) / 5.0F;
            float at = Mth.PI * k / 7.0F;
            float size = 1.6F - Mth.sin(at);
            float pulse = Mth.square(Mth.sin(state.ageInTicks / 12.0F - at) * 0.33F);
            this.swells[k].xScale = this.swells[k].zScale = size + pulse;
            this.swells[k].yScale = size * 0.9F;
        }
    }
}
