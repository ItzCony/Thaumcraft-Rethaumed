package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.client.gui.BookRecipes;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.tiles.crafting.TileThaumatorium;

/** Port of 1.12.2 TileThaumatoriumRenderer: shows what the chosen recipes make on the front, one after another. */
public class TileThaumatoriumRenderer implements BlockEntityRenderer<TileThaumatorium, TileThaumatoriumRenderer.State> {
    private final ItemModelResolver itemModels;

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
    }

    public TileThaumatoriumRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileThaumatorium tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockThaumatorium.FACING);
        ItemStack shown = ItemStack.EMPTY;
        if (!tile.orders.isEmpty()) {
            int i = Minecraft.getInstance().player.tickCount / 20 % tile.orders.size();
            RecipeHolder<?> holder = BookRecipes.recipes.byKey(tile.orders.get(i).recipe());
            if (holder != null && holder.value() instanceof CrucibleRecipe recipe) {
                shown = recipe.getRecipeOutput().copyWithCount(1);
            }
        }
        this.itemModels.updateForTopItem(state.item, shown, ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5F + state.facing.getStepX() / 1.99F, 1.125F, 0.5F + state.facing.getStepZ() / 1.99F);
        poseStack.mulPose(Axis.YP.rotationDegrees(switch (state.facing) {
            case NORTH -> 180.0F;
            case WEST -> 270.0F;
            case EAST -> 90.0F;
            default -> 0.0F;
        }));
        poseStack.scale(0.75F, 0.75F, 0.75F);
        // as ItemEntityRenderer, without the bobbing
        poseStack.translate(0.0F, 0.1F + 0.0625F - (float) state.item.getModelBoundingBox().minY, 0.0F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(TileThaumatorium tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0).inflate(0.1);
    }
}
