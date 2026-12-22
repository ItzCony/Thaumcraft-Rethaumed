package thaumcraft.client.renderers.models.gear;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.neoforged.neoforge.client.ClientHooks;

/**
 * Port of 1.12.2 ModelCustomArmor: armor with a shape of its own. It stands as the plain armor of its wearer
 * would, so each kind of wearer needs a model of its own.
 */
public abstract class ModelCustomArmor extends HumanoidModel<HumanoidRenderState> {
    private final HumanoidModel<HumanoidRenderState> worn;

    @SuppressWarnings("unchecked")
    protected ModelCustomArmor(HumanoidModel<?> worn, Consumer<PartDefinition> shape) {
        super(bake(shape));
        this.worn = (HumanoidModel<HumanoidRenderState>) worn;
    }

    private static ModelPart bake(Consumer<PartDefinition> shape) {
        MeshDefinition mesh = createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        // only the joints of the body, none of its boxes
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (String name : List.of("body", "right_arm", "left_arm", "right_leg", "left_leg")) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        shape.accept(root);
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    protected static CubeListBuilder cube(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    /** Those of the parts that this piece of the armor has. */
    protected final List<ModelPart> find(String... names) {
        return Stream.of(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)
                .flatMap(part -> Arrays.stream(names).filter(part::hasChild).map(part::getChild)).toList();
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        this.resetPose();
        this.worn.setupAnim(state);
        ClientHooks.copyModelProperties(this.worn, this);
        this.root.xScale = this.root.yScale = this.root.zScale = state.isBaby ? 1.0F : 1.01F;
    }
}
