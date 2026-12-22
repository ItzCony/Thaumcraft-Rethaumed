package thaumcraft.client.lib;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.network.MiscEventPayload;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/** What warp does to the eyes: port of the 1.12.2 ShaderHandler and of the mist and vignette of RenderEventHandler. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class WarpVision {
    private static final Identifier VIGNETTE = id("textures/misc/vignette.png");
    private static final int MIST_DURATION = 2400;
    private static final float MIST_DENSITY = 0.1F;
    /**
     * As the start of the fog: makes it exponential, with a density of 2 / end. Read by our copy of the vanilla
     * include/fog.glsl; under a resource pack that replaces that file it is a linear fog that hides as much on average.
     */
    private static final float EXPONENTIAL = -0.0009765625F;
    /** In the order 1.12 stacked them. */
    private static final Map<Holder<MobEffect>, Identifier> SHADERS = new LinkedHashMap<>();

    static {
        SHADERS.put(ModMobEffects.DEATH_GAZE, id("desaturate"));
        SHADERS.put(ModMobEffects.BLURRED_VISION, id("blur"));
        SHADERS.put(ModMobEffects.UNNATURAL_HUNGER, id("hunger"));
        SHADERS.put(ModMobEffects.SUN_SCORNED, id("sun_scorned"));
    }

    private static int mist = -1;
    private static float density;
    /** Ticks the edges of the screen still have to darken after the deadly gaze. */
    private static int gaze;
    private static float vignette;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    @SubscribeEvent
    static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(MiscEventPayload.TYPE, (payload, context) -> {
            if (payload.mist()) {
                mist = MIST_DURATION;
            } else if (!ModConfig.NO_STRESS.get()) {
                context.player().level().playLocalSound(context.player().getX(), context.player().getY(), context.player().getZ(),
                        ModSounds.HEARTBEAT.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
            }
        });
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            mist = -1;
            density = 0.0F;
            return;
        }
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        if (player.hasEffect(ModMobEffects.DEATH_GAZE)) {
            gaze = 10;
        } else if (gaze > 0) {
            gaze--;
        }
        if (mist >= 0) {
            if (mist < 100) {
                density = MIST_DENSITY * mist / 100.0F;
            } else if (density < MIST_DENSITY) {
                density += 0.001F;
            }
            mist--;
        }
    }

    @SubscribeEvent
    static void onFog(ViewportEvent.RenderFog event) {
        if (mist >= 0 && density > 0.0F) {
            event.setNearPlaneDistance(EXPONENTIAL);
            event.setFarPlaneDistance(2.0F / density);
        }
    }

    /** Called between the world and the interface. */
    public static void applyShaders(GraphicsResourceAllocator resources) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || ModConfig.DISABLE_SHADERS.get()) {
            return;
        }
        SHADERS.forEach((effect, id) -> {
            if (mc.player.hasEffect(effect)) {
                PostChain chain = mc.getShaderManager().getPostChain(id, LevelTargetBundle.MAIN_TARGETS);
                if (chain != null) {
                    chain.process(mc.getMainRenderTarget(), resources);
                }
            }
        });
    }

    @SubscribeEvent
    static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, id("vignette"), WarpVision::drawVignette);
    }

    private static void drawVignette(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        // 1.12 drew it before the portal overlay and once more after it
        for (int i = 0; i < 2; i++) {
            vignette += ((gaze > 0 ? 1.0F : 0.0F) - vignette) * 0.01F;
            if (vignette > 0.002F) {
                float b = Mth.clamp(vignette * (1.0F + Mth.sin(mc.player.tickCount / 2.0F) * 0.1F), 0.0F, 1.0F);
                g.blit(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0.0F, 0.0F, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(),
                        ARGB.colorFromFloat(1.0F, b, b, b));
            }
        }
    }

    private WarpVision() {}
}
