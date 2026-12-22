package thaumcraft.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import org.jspecify.annotations.Nullable;

import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.common.lib.utils.EntityUtils;

/**
 * Port of 1.12.2 RenderEventHandler.drawTagsOnContainer: the aspects of the creature seen through the Thaumometer,
 * above its head and through walls, and with goggles what is in the container that the player looks at.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class AspectTagRenderer {
    private static final ContextKey<List<Tags>> TAGS = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspect_tags"));
    private static final int PER_ROW = 5;
    /** Where the 1.12 formula for the growing tag ends up, and how fast it gets there. */
    private static final float FULL_SIZE = 0.26F;
    private static final float GROWTH = 0.27F;

    /** Per tick, when there is nothing to show. */
    private static final float SHRINKING = 0.015F;

    /** @param centre what the tags belong to; they turn as it would */
    private record Tags(AspectList aspects, Vec3 pos, Vec3 centre, float size) {}

    private static @Nullable Entity target;
    private static @Nullable BlockHitResult container;
    private static float size;
    private static float oldSize;

    /** Every client tick. */
    public static void tick(@Nullable Entity looked) {
        Minecraft mc = Minecraft.getInstance();
        target = looked;
        container = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && EntityUtils.hasGoggles(mc.player) ? hit : null;
        oldSize = size;
        size = target == null && contents() == null ? Math.max(0.0F, size - SHRINKING) : size + (FULL_SIZE - size) * GROWTH;
    }

    private static @Nullable AspectList contents() {
        Level level = Minecraft.getInstance().level;
        AspectList aspects = level != null && container != null && level.getBlockEntity(container.getBlockPos()) instanceof IAspectContainer tile
                ? tile.getAspects() : null;
        return aspects == null || aspects.size() == 0 ? null : aspects;
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        List<Tags> tags = new ArrayList<>();
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float shown = Mth.lerp(partial, oldSize, size);
        if (target != null && !target.isRemoved()) {
            AspectList aspects = AspectHelper.getEntityAspects(target);
            if (aspects != null && aspects.size() > 0) {
                Vec3 pos = target.getPosition(partial).add(0.0, target.getBbHeight() + 0.5, 0.0);
                tags.add(new Tags(aspects, pos, pos, shown));
            }
        }
        AspectList contents = contents();
        if (contents != null) {
            BlockPos block = container.getBlockPos();
            boolean spaceAbove = Minecraft.getInstance().level.isEmptyBlock(block.above());
            Vec3 centre = Vec3.atCenterOf(block);
            Vec3 side = (spaceAbove ? Direction.UP : container.getDirection()).getUnitVec3().scale(shown * 2.0);
            tags.add(new Tags(contents, centre.add(side).add(0.0, spaceAbove ? 0.4 : 0.0, 0.0), centre, shown));
        }
        event.getRenderState().setRenderData(TAGS, tags);
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        for (Tags tags : event.getLevelRenderState().getRenderDataOrDefault(TAGS, List.of())) {
            submit(event, tags);
        }
    }

    private static void submit(SubmitCustomGeometryEvent event, Tags tags) {
        PoseStack pose = event.getPoseStack();
        Vec3 at = tags.pos.subtract(event.getLevelRenderState().cameraRenderState.pos);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotation(AirTextRenderer.yawTo(tags.centre, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false))));
        pose.scale(tags.size, -tags.size, tags.size); // x to the right, y down, as in a GUI
        int index = 0;
        for (Aspect aspect : tags.aspects.getAspects()) {
            int row = index / PER_ROW;
            int inRow = Math.min(PER_ROW, tags.aspects.size() - row * PER_ROW);
            pose.pushPose();
            pose.translate((inRow / 2.0F - 0.5F - index % PER_ROW) * 4.0F * tags.size, -row * 1.05F, 0.0F);
            submitTag(event.getSubmitNodeCollector(), pose, aspect, tags.aspects.getAmount(aspect));
            pose.popPose();
            index++;
        }
        pose.popPose();
    }

    private static void submitTag(SubmitNodeCollector collector, PoseStack pose, Aspect aspect, int amount) {
        int color = ARGB.color(191, aspect.getColor());
        collector.submitCustomGeometry(pose, RenderTypes.textSeeThrough(aspect.getImage()), (last, buffer) -> {
            vertex(last, buffer, 0, 0, color);
            vertex(last, buffer, 0, 1, color);
            vertex(last, buffer, 1, 1, color);
            vertex(last, buffer, 1, 0, color);
        });
        if (amount < 0) {
            return; // the filter of a tube
        }
        Font font = Minecraft.getInstance().font;
        String text = Integer.toString(amount);
        pose.translate(0.0F, 0.0F, 0.01F);
        pose.scale(0.04F, 0.04F, 0.04F);
        collector.order(1).submitText(pose, 13 - font.width(text), 6, Component.literal(text).getVisualOrderText(), true,
                Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int u, int v, int color) {
        buffer.addVertex(pose, u - 0.5F, v - 0.5F, 0.0F).setColor(color).setUv(u, v).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private AspectTagRenderer() {}
}
