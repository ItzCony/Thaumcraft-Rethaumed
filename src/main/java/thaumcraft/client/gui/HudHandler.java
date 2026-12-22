package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.common.items.tools.ItemThaumometer;
import thaumcraft.common.lib.network.AuraPayload;
import thaumcraft.common.lib.network.KnowledgeGainPayload;
import thaumcraft.init.ModSounds;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.renderers.AspectTagRenderer;

/**
 * Port of 1.12.2 HudHandler: the aura gauge of the Thaumometer, and the knowledge that flies into the book when it is
 * gained. TODO(casters): the gauntlet's dial; TODO(warp): the sanity checker.
 */
public final class HudHandler {
    private static final Identifier HUD = GuiUtil.texture("gui/hud");
    private static final Identifier BOOK = GuiUtil.texture("item/thaumonomicon");
    private static final float GAUGE_MAX = 525.0F;
    private static final int GAUGE_H = 64;

    public static AuraPayload aura = new AuraPayload(0, 0.0F, 0.0F);
    private static final List<Gain> GAINS = new ArrayList<>();
    private static float bookFade;
    /** Seen through the Thaumometer. */
    private static @Nullable Entity creature;

    private static final class Gain {
        final KnowledgeType type;
        final String category;
        final int max;
        final int fromX;
        final int fromY;
        int left;

        Gain(KnowledgeGainPayload p, Random rand) {
            this.type = p.knowledge();
            this.category = p.category();
            this.max = this.left = 40 + rand.nextInt(20);
            this.fromX = rand.nextInt(32);
            this.fromY = rand.nextInt(32);
        }
    }

    public static void onGain(KnowledgeGainPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        GAINS.add(new Gain(payload, new Random()));
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.LEARN.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
    }

    public static void tick(LocalPlayer player) {
        GAINS.removeIf(gain -> gain.left-- <= 0);
        bookFade = Mth.clamp(bookFade + (GAINS.isEmpty() ? -1.0F : 10.0F), 0.0F, 40.0F);
        if (!holdsThaumometer(player)) {
            creature = null;
        } else if (player.tickCount % 5 == 0) {
            creature = ItemThaumometer.hint(player);
        }
        AspectTagRenderer.tick(creature);
    }

    private static boolean holdsThaumometer(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof ItemThaumometer || player.getOffhandItem().getItem() instanceof ItemThaumometer;
    }

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (bookFade > 0.0F) {
            renderGains(g, partial);
        }
        if (holdsThaumometer(mc.player)) {
            renderGauge(g, mc.player, partial);
        }
    }

    /** Each point grows somewhere near the corner, then flies into the book. */
    private static void renderGains(GuiGraphicsExtractor g, float partial) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        GuiUtil.full(g, BOOK, w - 17, h - 17, 16, ARGB.white(bookFade / 40.0F));
        for (Gain gain : GAINS) {
            float left = Math.max(0.0F, gain.left - partial) / gain.max;
            float flight = left < 0.66F ? Mth.sin(left / 0.66F * Mth.HALF_PI) : 1.0F; // 1 to 0
            float size = left < 0.66F ? left / 0.66F : Mth.sin((1.0F - left) / 0.34F * Mth.HALF_PI);
            g.pose().pushMatrix();
            g.pose().translate(w - 9 - (w / 4.0F + gain.fromX) * flight, h - 9 - (h / 3.0F + gain.fromY) * flight);
            g.pose().scale(Math.max(0.01F, size));
            GuiResearchPage.drawKnowledgeIcon(g, gain.type, gain.category, -8, -8);
            g.pose().popMatrix();
        }
    }

    private static void renderGauge(GuiGraphicsExtractor g, LocalPlayer player, float partial) {
        float base = Mth.clamp(aura.base() / GAUGE_MAX, 0.0F, 1.0F);
        float vis = Mth.clamp(aura.vis() / GAUGE_MAX, 0.0F, 1.0F);
        float flux = Mth.clamp(aura.flux() / GAUGE_MAX, 0.0F, 1.0F);
        if (vis + flux > 1.0F) {
            float m = 1.0F / (vis + flux);
            base *= m;
            vis *= m;
            flux *= m;
        }
        float time = player.tickCount + partial;
        g.pose().pushMatrix();
        g.pose().translate(2.0F, 0.0F);
        if (vis > 0.0F) {
            float y = 10.0F + (1.0F - vis) * GAUGE_H;
            bar(g, y, vis, 0xFFB366E6, 96, 56 + (int) time % GAUGE_H, 0x80FFFFFF);
            if (player.isShiftKeyDown()) {
                GuiUtil.text(g, String.format("%.1f", aura.vis()), 16, y, 0.5F, 0xFFEEAAFF, false, true);
            }
        }
        if (flux > 0.0F) {
            float y = 10.0F + (1.0F - flux - vis) * GAUGE_H;
            bar(g, y, flux, 0xFF401A4D, 104, 120 - (int) (time / 3.0F) % GAUGE_H, 0x80B366FF);
            if (player.isShiftKeyDown()) {
                GuiUtil.text(g, String.format("%.1f", aura.flux()), 16, y - 4, 0.5F, 0xFFAA11BB, false, true);
            }
        }
        GuiUtil.rect(g, HUD, 1, 1, 72, 48, 16, 80);
        g.pose().translate(0.0F, 8.0F + (1.0F - base) * GAUGE_H);
        GuiUtil.rect(g, HUD, 2, 0, 117, 61, 14, 5);
        g.pose().popMatrix();
    }

    private static void bar(GuiGraphicsExtractor g, float y, float part, int color, int u, int v, int glow) {
        g.pose().pushMatrix();
        g.pose().translate(5.0F, y);
        g.pose().pushMatrix();
        g.pose().scale(1.0F, part);
        GuiUtil.rect(g, HUD, 0, 0, 88, 56, 8, GAUGE_H, color);
        g.pose().popMatrix();
        GuiUtil.glow(g, HUD, 0, 0, u, v, 8, Math.max(1, (int) (part * GAUGE_H)), glow);
        g.pose().popMatrix();
    }

    private HudHandler() {}
}
