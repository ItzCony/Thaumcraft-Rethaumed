package thaumcraft.client.renderers.entity;

import java.util.Random;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.entities.monster.cult.EntityCultistCleric;

/** Port of 1.12.2 RenderCultist and RenderCultistLeader: a cleric in a ritual hovers, tied to what it feeds. */
public class RenderCultist extends HumanoidMobRenderer<Monster, RenderCultist.State, HumanoidModel<RenderCultist.State>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/cultist.png");
    private static final RenderType LINE = ParticleEngine.litTranslucent("thaumcraft_floaty_line", "textures/misc/wispy.png");
    private static final int LINE_COLOR = ARGB.color(204, 0x110011);
    private static final float LINE_WIDTH = 0.25F;
    private static final float LINE_SPEED = -0.03F;

    private final float scale;

    public static class State extends HumanoidRenderState {
        /** Where the ritual is, from the feet; null without one. */
        @Nullable Vec3 ritual;
        /** From the ritual to over the head. */
        Vec3 line = Vec3.ZERO;
        /** The head in the world, it shifts the waves of the line. */
        Vec3 head = Vec3.ZERO;
        float bob;
        /** How much of the line is there. */
        float grown;
    }

    public RenderCultist(EntityRendererProvider.Context context, float scale) {
        super(context, body(), 0.5F);
        this.scale = scale;
        // 1.12 gave them armor that is no bigger than they are
        this.addLayer(new HumanoidArmorLayer<>(this, new ArmorModelSet<>(armor("head"), armor("body", "left_arm", "right_arm"),
                armor("body", "left_leg", "right_leg"), armor("left_leg", "right_leg")), context.getEquipmentRenderer()));
    }

    private static HumanoidModel<State> body() {
        return new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32).bakeRoot());
    }

    private static HumanoidModel<State> armor(String... parts) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        mesh.getRoot().retainPartsAndChildren(Set.of(parts));
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Monster cultist, State state, float partialTicks) {
        super.extractRenderState(cultist, state, partialTicks);
        state.ritual = null;
        if (cultist instanceof EntityCultistCleric cleric && cleric.isRitualist()) {
            float time = cleric.tickCount + partialTicks + new Random(cleric.getId()).nextInt(1000);
            state.bob = Mth.sin(time / 9.0F) * 0.1F + 0.21F;
            Vec3 ritual = Vec3.atLowerCornerWithOffset(cleric.getHomePosition(), 0.5, 1.5 - state.bob, 0.5);
            state.head = cleric.position().add(0.0, cleric.getEyeHeight() * 1.2F, 0.0);
            state.line = state.head.subtract(ritual);
            state.ritual = ritual.subtract(state.x, state.y, state.z);
            state.grown = Math.min(cleric.tickCount, 10) / 10.0F;
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        if (state.ritual != null) {
            poseStack.translate(0.0F, state.bob, 0.0F);
        }
        super.submit(state, poseStack, collector, camera);
        if (state.ritual != null) {
            poseStack.translate(state.ritual);
            collector.submitCustomGeometry(poseStack, LINE, (pose, buffer) -> {
                floatyLine(pose, buffer, state, 0.0F, LINE_WIDTH);
                floatyLine(pose, buffer, state, LINE_WIDTH, 0.0F);
            });
        }
        poseStack.popPose();
    }

    /** 1.12 drawFloatyLine: one of its two ribbons, wide in x or in y. sic: it shows from one side only. */
    private static void floatyLine(PoseStack.Pose pose, VertexConsumer buffer, State state, float wideX, float wideY) {
        float time = System.nanoTime() / 30000000L;
        float wave = time % 32767.0F / 5.0F;
        float distance = (float) state.line.length();
        float length = Math.round(distance) * 6.0F;
        float x0 = 0.0F;
        float y0 = 0.0F;
        float z0 = 0.0F;
        float u0 = 0.0F;
        for (int i = 0; i <= length * state.grown; i++) {
            float along = i / length;
            float swing = (1.0F - Math.abs(i - length / 2.0F) / (length / 2.0F)) * 0.5F;
            float phase = distance * (1.0F - along) * 6.0F - wave;
            float x = (float) (state.line.x + Mth.sin((float) (state.head.z % 16.0 + phase) / 4.0F) * swing) * along;
            float y = (float) (state.line.y + Mth.sin((float) (state.head.x % 16.0 + phase) / 3.0F) * swing) * along;
            float z = (float) (state.line.z + Mth.sin((float) (state.head.y % 16.0 + phase) / 2.0F) * swing) * along;
            float u = (1.0F - along) * distance - time * LINE_SPEED;
            if (i > 0) {
                vertex(pose, buffer, x0 - wideX, y0 - wideY, z0, u0, 1.0F, state.lightCoords);
                vertex(pose, buffer, x0 + wideX, y0 + wideY, z0, u0, 0.0F, state.lightCoords);
                vertex(pose, buffer, x + wideX, y + wideY, z, u, 0.0F, state.lightCoords);
                vertex(pose, buffer, x - wideX, y - wideY, z, u, 1.0F, state.lightCoords);
            }
            x0 = x;
            y0 = y;
            z0 = z;
            u0 = u;
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(pose, x, y, z).setUv(u, v).setColor(LINE_COLOR).setLight(light);
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        poseStack.scale(this.scale, this.scale, this.scale);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
