package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.client.renderers.tile.TilePatternCrafterRenderer;
import thaumcraft.init.ModItems;

/** Port of BaublesRenderLayer of Baubles 1.5.2 and of what 1.12.2 ItemGoggles and ItemCuriosityBand drew in it: a slab before the face. */
public class BaublesRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Map<Item, RenderType> HEAD = Map.of(
            ModItems.GOGGLES.get(), type("goggles_bauble"),
            ModItems.CURIOSITY_BAND.get(), type("curiosity_band_worn"));
    /** Pixels of the slab across and up, sic. */
    private static final int WIDTH = 16;
    private static final int HEIGHT = 26;

    public BaublesRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    private static RenderType type(String texture) {
        return RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/item/" + texture + ".png"));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player) || player.hasEffect(MobEffects.INVISIBILITY)) {
            return;
        }
        for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
            RenderType type = HEAD.get(stack.getItem());
            if (type == null) {
                continue;
            }
            // sic: the goggles of 1.12 left room for a helmet even without one
            boolean helmet = stack.is(ModItems.GOGGLES) || !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
            poseStack.pushPose();
            this.getParentModel().root().translateAndRotate(poseStack);
            this.getParentModel().head.translateAndRotate(poseStack);
            // the steps of IRenderBauble.Helper: to the eyes, to the face, to its size
            poseStack.mulPose(Axis.YP.rotationDegrees(-270.0F));
            poseStack.translate(0.0F, -1.62F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.translate(0.0F, -4.35F, -1.27F);
            poseStack.translate(0.0F, 3.0F, 1.0F);
            poseStack.scale(0.55F, 0.55F, 0.55F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.translate(-0.5F, -0.5F, helmet ? 0.12F : 0.0F);
            collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> TilePatternCrafterRenderer.extrude(pose, buffer, light, WIDTH, HEIGHT, 0.1F));
            poseStack.popPose();
        }
    }
}
