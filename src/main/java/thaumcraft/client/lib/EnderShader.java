package thaumcraft.client.lib;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;

/** Port of the 1.12.2 "ender" shader (ShaderHelper): whatever it draws is a window to a field of stars. */
public final class EnderShader {
    public static final Identifier STARS = Identifier.withDefaultNamespace("textures/entity/end_portal/end_portal.png");

    /** A glow around things. */
    public static final RenderPipeline ADDITIVE = pipeline("ender_additive", BlendFunction.LIGHTNING, false);
    public static final RenderPipeline THROUGH = pipeline("ender_through", BlendFunction.LIGHTNING, false, CompareOp.ALWAYS_PASS);
    public static final RenderPipeline SOLID = pipeline("ender_solid", BlendFunction.TRANSLUCENT, true);
    public static final List<RenderPipeline> PIPELINES = List.of(ADDITIVE, THROUGH, SOLID);

    public static final RenderType TYPE_ADDITIVE = type("thaumcraft_ender_additive", ADDITIVE);
    /** The same, seen through walls. */
    public static final RenderType TYPE_THROUGH = type("thaumcraft_ender_through", THROUGH);
    public static final RenderType TYPE_SOLID = type("thaumcraft_ender_solid", SOLID);

    private static RenderPipeline pipeline(String name, BlendFunction blend, boolean depthWrite) {
        return pipeline(name, blend, depthWrite, CompareOp.LESS_THAN_OR_EQUAL);
    }

    private static RenderPipeline pipeline(String name, BlendFunction blend, boolean depthWrite, CompareOp depthTest) {
        Identifier shader = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "core/ender");
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/" + name))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                // the format of the particles; colour and light do not matter
                .withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
                .withColorTargetState(new ColorTargetState(blend))
                .withDepthStencilState(new DepthStencilState(depthTest, depthWrite))
                .withCull(false)
                .build();
    }

    private static RenderType type(String name, RenderPipeline pipeline) {
        return RenderType.create(name, RenderSetup.builder(pipeline).withTexture("Sampler0", STARS).createRenderSetup());
    }

    /** The time that the shader wants as the first texture coordinate: the particles have no uniform for it. */
    public static float time() {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        return viewer == null ? 0.0F : viewer.tickCount;
    }

    /** @param at relative to the camera */
    public static void vertex(VertexConsumer buffer, Vector3f at) {
        buffer.addVertex(at.x, at.y, at.z).setUv(time(), 0.0F).setColor(-1).setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private EnderShader() {}
}
