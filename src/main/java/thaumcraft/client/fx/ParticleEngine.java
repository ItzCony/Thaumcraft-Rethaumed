package thaumcraft.client.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import thaumcraft.Thaumcraft;

/**
 * Port of 1.12.2 ParticleEngine: draws the 1.12 sheet of particles in layers 0 (additive), 1 (translucent), 2 and 3 (the same
 * without a depth test), all in full light and without fog, and layer 4 (additive) over the interface. The layers are groups of the
 * vanilla engine, which ticks them and forgets them with the level.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class ParticleEngine {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/misc/particles.png");

    private static final RenderPipeline[] PIPELINES = {
        pipeline("particle_additive", BlendFunction.LIGHTNING, true), pipeline("particle_translucent", BlendFunction.TRANSLUCENT, true),
        pipeline("particle_additive_no_depth", BlendFunction.LIGHTNING, false), pipeline("particle_translucent_no_depth", BlendFunction.TRANSLUCENT, false)
    };

    /** For what is drawn in the world with the additive layer that shows through walls. */
    public static RenderType seeThroughAdditive(String name, String texture) {
        return RenderType.create(name, RenderSetup.builder(PIPELINES[2])
                .withTexture("Sampler0", Identifier.fromNamespaceAndPath(Thaumcraft.MODID, texture)).createRenderSetup());
    }
    /** For a picture that 1.12 drew into the world with nothing but its colour, not even light. */
    public static RenderType plain(String name, Identifier texture, boolean depth) {
        return RenderType.create(name, RenderSetup.builder(PIPELINES[depth ? 1 : 3]).withTexture("Sampler0", texture).createRenderSetup());
    }

    /** The same for something solid. */
    public static RenderType plainSolid(String name, Identifier texture) {
        return RenderType.create(name, RenderSetup.builder(PLAIN_SOLID).withTexture("Sampler0", texture).createRenderSetup());
    }

    /** For what 1.12 gave to the vanilla engine: with light and fog, but without its limit of opacity. */
    public static final RenderPipeline LIT_ADDITIVE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/particle_lit_additive"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "core/particle"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();
    /** The same for what is not additive. */
    private static final RenderPipeline LIT_TRANSLUCENT = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/particle_lit_translucent"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "core/particle"))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();
    /** For a picture that 1.12 drew into the world with light, see-through and without depth. */
    public static RenderType litTranslucent(String name, String texture) {
        return RenderType.create(name, RenderSetup.builder(LIT_TRANSLUCENT)
                .withTexture("Sampler0", Identifier.fromNamespaceAndPath(Thaumcraft.MODID, texture)).useLightmap().createRenderSetup());
    }

    private static final RenderPipeline PLAIN_SOLID = PIPELINES[1].toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/plain_solid"))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
            .build();

    public static final RenderPipeline GUI_ADDITIVE = RenderPipelines.GUI_TEXTURED.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/gui_additive"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .build();

    /** 1.12 drew the last layer first. */
    private static final ParticleRenderType[] GROUPS = new ParticleRenderType[4];
    private static final ParticleRenderType LIT = new ParticleRenderType("thaumcraft:lit");
    private static final SingleQuadParticle.Layer[] SHEETS = new SingleQuadParticle.Layer[4];
    static {
        for (int i = 0; i < 4; i++) {
            GROUPS[i] = new ParticleRenderType("thaumcraft:layer_" + i);
            SHEETS[i] = layer(i, TEXTURE);
        }
    }

    private record Delayed(Particle particle, ClientLevel level, int[] ticks) {}

    private static final List<Delayed> DELAYED = new ArrayList<>();
    private static final List<FXGenericGui> GUI = new ArrayList<>();

    private static RenderPipeline pipeline(String name, BlendFunction blend, boolean depth) {
        // the shaders of the interface neither light nor fog what they draw
        return RenderPipelines.GUI_TEXTURED.toBuilder()
                .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/" + name))
                .withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
                .withColorTargetState(new ColorTargetState(blend))
                .withDepthStencilState(depth ? Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)) : Optional.empty())
                .withCull(false)
                .build();
    }

    static SingleQuadParticle.Layer sheet(int layer) {
        return SHEETS[layer];
    }

    static SingleQuadParticle.Layer layer(int layer, Identifier texture) {
        return new SingleQuadParticle.Layer(true, texture, PIPELINES[layer]);
    }

    static SingleQuadParticle.Layer lit(Identifier texture) {
        return new SingleQuadParticle.Layer(true, texture, LIT_TRANSLUCENT);
    }

    static SingleQuadParticle.Layer litAdditive(Identifier texture) {
        return new SingleQuadParticle.Layer(true, texture, LIT_ADDITIVE);
    }

    static ParticleRenderType group(int layer) {
        return GROUPS[layer];
    }

    static ParticleRenderType litGroup() {
        return LIT;
    }

    public static void addEffect(Particle particle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        int skipped = mc.options.particles().get().ordinal() + (mc.getFps() < 30 ? 1 : 0);
        if (mc.level.getRandom().nextInt(3) >= skipped) {
            if (particle instanceof FXGenericGui gui) {
                if (GUI.size() >= limit()) {
                    GUI.removeFirst();
                }
                GUI.add(gui);
            } else {
                mc.particleEngine.add(particle);
            }
        }
    }

    public static void addEffectWithDelay(Particle particle, int delay) {
        DELAYED.add(new Delayed(particle, Minecraft.getInstance().level, new int[] {delay}));
    }

    private static int limit() {
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        return status == ParticleStatus.MINIMAL ? 500 : status == ParticleStatus.DECREASED ? 1000 : 2000;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        DELAYED.removeIf(delayed -> {
            if (delayed.level != mc.level) {
                return true;
            }
            if (--delayed.ticks[0] > 0) {
                return false;
            }
            addEffect(delayed.particle);
            return true;
        });
        GUI.removeIf(particle -> {
            particle.tick();
            return !particle.isAlive();
        });
    }

    /** The layer over the interface. */
    public static void renderGui(GuiGraphicsExtractor graphics, float partialTick) {
        GUI.forEach(particle -> particle.render(graphics, partialTick));
    }

    @SubscribeEvent
    static void registerGroups(RegisterParticleGroupsEvent event) {
        event.register(LIT, engine -> new Group(engine, false));
        for (int i = 3; i >= 0; i--) {
            event.register(GROUPS[i], engine -> new Group(engine, true));
        }
    }

    @SubscribeEvent
    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        for (RenderPipeline pipeline : PIPELINES) {
            event.registerPipeline(pipeline);
        }
        event.registerPipeline(LIT_ADDITIVE);
        event.registerPipeline(LIT_TRANSLUCENT);
        event.registerPipeline(GUI_ADDITIVE);
        event.registerPipeline(PLAIN_SOLID);
    }

    private static final class Group extends ParticleGroup<FXParticle> {
        private final FXRenderState state = new FXRenderState();
        private final boolean limited;

        private Group(net.minecraft.client.particle.ParticleEngine engine, boolean limited) {
            super(engine);
            this.limited = limited;
        }

        @Override
        public void add(Particle particle) {
            if (this.limited && this.particles.size() >= limit()) {
                this.particles.remove();
            }
            super.add(particle);
        }

        /** Not culled by the view, as in 1.12: the test looks at the middle only, and many of these are big or long. */
        @Override
        public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
            this.state.clear();
            for (FXParticle particle : this.particles) {
                particle.extract(this.state, camera, partialTick);
            }
            return this.state;
        }
    }

    private ParticleEngine() {}
}
