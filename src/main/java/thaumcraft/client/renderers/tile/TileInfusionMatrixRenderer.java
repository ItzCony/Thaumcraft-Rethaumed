package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 TileInfusionMatrixRenderer: eight cubes that turn and tremble, their glowing runes and the crafting halo. */
public class TileInfusionMatrixRenderer implements BlockEntityRenderer<TileInfusionMatrix, TileInfusionMatrixRenderer.State> {
    private static final Identifier TEX_NORMAL = texture("infuser_normal");
    private static final Identifier TEX_ANCIENT = texture("infuser_ancient");
    private static final Identifier TEX_ELDRITCH = texture("infuser_eldritch");
    private static final int HALO_RAYS = 20;

    private final ModelPart cube = cube(0);
    /** The same cube with the runes from the lower half of the texture. */
    private final ModelPart runes = cube(32);

    public TileInfusionMatrixRenderer(BlockEntityRendererProvider.Context context) {}

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/block/" + name + ".png");
    }

    private static ModelPart cube(int v) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cube", CubeListBuilder.create().texOffs(0, v).mirror().addBox(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    public static class State extends BlockEntityRenderState {
        Identifier texture = TEX_NORMAL;
        boolean active;
        boolean crafting;
        float ticks;
        float startUp;
        float stability;
        int craftCount;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileInfusionMatrix tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        BlockState pillar = tile.getLevel().getBlockState(tile.getBlockPos().offset(-1, -2, -1));
        state.texture = pillar.is(ModBlocks.PILLAR_ANCIENT.get()) ? TEX_ANCIENT : pillar.is(ModBlocks.PILLAR_ELDRITCH.get()) ? TEX_ELDRITCH : TEX_NORMAL;
        state.active = tile.active;
        state.crafting = tile.crafting;
        state.ticks = tile.getLevel().getGameTime() % 360_000L + partialTicks;
        state.startUp = tile.startUp;
        state.stability = tile.stability;
        state.craftCount = tile.craftCount;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.ticks % 360.0F * state.startUp));
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F * state.startUp));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F * state.startUp));
        float tremble = !state.active ? 0.0F : 0.01F * state.startUp * Math.min(6.0F,
                1.0F + (state.stability < 0.0F ? -state.stability * 0.66F : 1.0F) * (Math.min(state.craftCount, 50) / 50.0F));
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int c = 0; c < 2; c++) {
                    poseStack.pushPose();
                    poseStack.translate(
                            Mth.sin((state.ticks + a * 10) / 15.0F) * tremble + (a == 0 ? -0.25F : 0.25F),
                            Mth.sin((state.ticks + b * 10) / 14.0F) * tremble + (b == 0 ? -0.25F : 0.25F),
                            Mth.sin((state.ticks + c * 10) / 13.0F) * tremble + (c == 0 ? -0.25F : 0.25F));
                    poseStack.mulPose(Axis.XP.rotationDegrees(a * 90.0F));
                    poseStack.mulPose(Axis.YP.rotationDegrees(b * 90.0F));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(c * 90.0F));
                    poseStack.scale(0.45F, 0.45F, 0.45F);
                    collector.submitModelPart(this.cube, poseStack, RenderTypes.entityCutout(state.texture), state.lightCoords,
                            OverlayTexture.NO_OVERLAY, null);
                    if (state.active) {
                        // additive: the strength goes into the colour, not into the alpha
                        float glow = (Mth.sin((state.ticks + a * 2 + b * 3 + c * 4) / 4.0F) * 0.1F + 0.2F) * state.startUp;
                        collector.order(1).submitModelPart(this.runes, poseStack, RenderTypes.energySwirl(state.texture, 0.0F, 0.0F),
                                LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null,
                                ARGB.colorFromFloat(1.0F, 0.8F * glow, 0.1F * glow, glow), null);
                    }
                    poseStack.popPose();
                }
            }
        }
        poseStack.popPose();
        if (state.crafting && state.craftCount > 0) {
            collector.order(2).submitCustomGeometry(poseStack, RenderTypes.dragonRays(), (pose, buffer) -> halo(pose, buffer, state.craftCount));
        }
        poseStack.popPose();
    }

    private static void halo(PoseStack.Pose pose, VertexConsumer buffer, int craftCount) {
        float turn = craftCount / 500.0F;
        float size = Math.min(craftCount, 50) / 50.0F / 20.0F;
        // past 500 ticks the brightness wraps around and fades again, as in 1.12
        int inner = ARGB.color((int) (255.0F * (1.0F - turn)) & 0xFF, 0xFFFFFF);
        int outer = 0xFF00FF;
        RandomSource random = RandomSource.create(245L);
        PoseStack rays = new PoseStack();
        rays.last().set(pose);
        for (int i = 0; i < HALO_RAYS; i++) {
            rays.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            rays.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            rays.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F));
            rays.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            rays.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            rays.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F + turn * 360.0F));
            float length = (random.nextFloat() * 20.0F + 5.0F) * size;
            float width = (random.nextFloat() * 2.0F + 1.0F) * size;
            float[][] rim = {{-0.866F * width, -0.5F * width}, {0.866F * width, -0.5F * width}, {0.0F, width}};
            for (int side = 0; side < 3; side++) {
                float[] from = rim[side];
                float[] to = rim[(side + 1) % 3];
                buffer.addVertex(rays.last(), 0.0F, 0.0F, 0.0F).setColor(inner);
                buffer.addVertex(rays.last(), from[0], length, from[1]).setColor(outer);
                buffer.addVertex(rays.last(), to[0], length, to[1]).setColor(outer);
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(TileInfusionMatrix tile) {
        return new AABB(tile.getBlockPos()).inflate(1.0);
    }
}
