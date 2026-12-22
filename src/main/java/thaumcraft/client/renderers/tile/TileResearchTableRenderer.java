package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.common.blocks.crafting.BlockResearchTable;
import thaumcraft.common.tiles.crafting.TileResearchTable;

/** Port of 1.12.2 TileResearchTableRenderer and ModelResearchTable: the ink and quill, and a scroll while a theory is worked on. */
public class TileResearchTableRenderer implements BlockEntityRenderer<TileResearchTable, TileResearchTableRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityTranslucent(
            Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/research_table_model.png"));

    private final ItemModelResolver itemModels;
    /** Made late: there are no item stacks yet when the renderers are. */
    private @Nullable ItemStack quill;
    private final ModelPart inkwell;
    private final ModelPart scrollTube;
    private final ModelPart scrollRibbon;

    public TileResearchTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
        MeshDefinition mesh = new MeshDefinition();
        PartPose scroll = PartPose.offsetAndRotation(-2.0F, -2.0F, 2.0F, 0.0F, 10.0F, 0.0F); // sic: ten radians
        mesh.getRoot().addOrReplaceChild("inkwell", CubeListBuilder.create().texOffs(0, 16).addBox(0.0F, 0.0F, 0.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-6.0F, -2.0F, 3.0F));
        mesh.getRoot().addOrReplaceChild("tube", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -0.5F, 0.0F, 8.0F, 2.0F, 2.0F), scroll);
        mesh.getRoot().addOrReplaceChild("ribbon", CubeListBuilder.create().texOffs(0, 4).addBox(-4.25F, -0.275F, 0.0F, 1.0F, 2.0F, 2.0F), scroll);
        ModelPart root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        this.inkwell = root.getChild("inkwell");
        this.scrollTube = root.getChild("tube");
        this.scrollRibbon = root.getChild("ribbon");
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState quill = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
        boolean tools;
        boolean theory;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileResearchTable tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockResearchTable.FACING);
        state.tools = tile.getItem(0).getItem() instanceof IScribeTools;
        state.theory = tile.data != null;
        if (this.quill == null) {
            this.quill = new ItemStack(Items.FEATHER);
            this.quill.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research_quill"));
        }
        this.itemModels.updateForTopItem(state.quill, this.quill, ItemDisplayContext.NONE, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.0F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(switch (state.facing) {
            case EAST -> 90.0F;
            case WEST -> 270.0F;
            case SOUTH -> 180.0F;
            default -> 0.0F;
        }));
        if (state.theory) {
            this.part(this.scrollTube, state, poseStack, collector, -1);
            poseStack.pushPose();
            poseStack.scale(1.2F, 1.2F, 1.2F);
            this.part(this.scrollRibbon, state, poseStack, collector, ARGB.opaque(Aspect.ALCHEMY.getColor()));
            poseStack.popPose();
        }
        if (state.tools) {
            this.part(this.inkwell, state, poseStack, collector, -1);
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.translate(-0.5F, 0.1F, 0.125F);
            poseStack.mulPose(Axis.YP.rotationDegrees(60.0F));
            poseStack.scale(0.5F, 0.5F, 0.5F);
            // 1.12 renderItemIn2D: from 0 to 1, behind the plane and mirrored; an item model has its middle at 0
            poseStack.translate(0.5F, 0.5F, -0.03125F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            state.quill.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }

    private void part(ModelPart part, State state, PoseStack poseStack, SubmitNodeCollector collector, int color) {
        collector.submitModelPart(part, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, color, null);
    }

    @Override
    public AABB getRenderBoundingBox(TileResearchTable tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }
}
