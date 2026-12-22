package thaumcraft.client.gui;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.gui.GuiLayer;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.client.renderers.AspectTagRenderer;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.tools.ItemThaumometer;
import thaumcraft.common.lib.events.SpecialArmorEvents;
import thaumcraft.common.lib.network.AuraPayload;
import thaumcraft.common.lib.network.KnowledgeGainPayload;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 HudHandler: the aura gauge of the Thaumometer, and the knowledge that flies into the book when it is
 * gained.
 */
public final class HudHandler {
    private static final Identifier ARMOR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
    private static final Identifier ARMOR_HALF = Identifier.withDefaultNamespace("hud/armor_half");
    private static final Identifier HUD = GuiUtil.texture("gui/hud");
    private static final Identifier BOOK = GuiUtil.texture("item/thaumonomicon");
    private static final float GAUGE_MAX = 525.0F;
    private static final int GAUGE_H = 64;
    private static final int SANITY_H = 48;

    public static AuraPayload aura = new AuraPayload(0, 0.0F, 0.0F);
    private static final List<Gain> GAINS = new ArrayList<>();
    private static float bookFade;
    /** Seen through the Thaumometer. */
    private static @Nullable Entity creature;

    private static final class Gain {
        final Identifier picture;
        final @Nullable Identifier category;
        final int max;
        final long seed;
        int left;

        Gain(KnowledgeGainPayload p, RandomSource rand) {
            this.picture = GuiUtil.texture("research/knowledge_" + p.knowledge().name().toLowerCase(Locale.ROOT));
            ResearchCategory c = ResearchCategories.CATEGORIES.get(p.category());
            this.category = c == null ? null : c.icon();
            this.max = this.left = 40 + rand.nextInt(20) + (p.knowledge() == KnowledgeType.THEORY ? 10 : 0);
            this.seed = rand.nextLong();
        }
    }

    public static void onGain(KnowledgeGainPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        GAINS.add(new Gain(payload, player.getRandom()));
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.LEARN.get(), SoundSource.AMBIENT, 1.0F, 1.0F, false);
    }

    public static void tick(LocalPlayer player) {
        if (GAINS.isEmpty()) {
            bookFade = Math.max(0.0F, bookFade - 1.0F);
        } else {
            bookFade = Math.min(40.0F, bookFade + 10.0F);
            GAINS.removeIf(gain -> gain.left-- <= 0);
        }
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
        if (mc.player == null || mc.screen != null) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        renderOverlay(g, partial);
        if (mc.options.hideGui || FocusRadial.hasMouse()) {
            return;
        }
        // one gauge under the other, the one of the main hand first
        boolean dial = false;
        boolean aura = false;
        boolean warp = false;
        g.pose().pushMatrix();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = mc.player.getItemInHand(hand);
            if (!dial && held.getItem() instanceof ICaster caster) {
                dial = true;
                renderDial(g, mc.player, held, caster);
                g.pose().translate(0.0F, ModConfig.DIAL_BOTTOM.get() ? 0.0F : 33.0F);
            } else if (!aura && held.getItem() instanceof ItemThaumometer) {
                aura = true;
                renderGauge(g, mc.player, partial);
                g.pose().translate(0.0F, 80.0F);
            } else if (!warp && held.is(ModItems.SANITY_CHECKER)) {
                warp = true;
                renderSanity(g, mc.player);
                g.pose().translate(0.0F, 75.0F);
            }
        }
        g.pose().popMatrix();
    }

    /** Special armor counts for more on the bar than its armor points, see {@link SpecialArmorEvents#getArmorDisplay}. */
    public static void renderArmorLevel(GuiGraphicsExtractor g, DeltaTracker delta, GuiLayer vanilla) {
        Minecraft mc = Minecraft.getInstance();
        int above = mc.gui.leftHeight;
        vanilla.render(g, delta);
        if (mc.gui.leftHeight == above || !(mc.getCameraEntity() instanceof Player player)) {
            return; // no bar
        }
        int points = player.getArmorValue();
        int shown = points + SpecialArmorEvents.getArmorDisplay(player);
        for (int i = 0; i < 10; i++) {
            int half = i * 2 + 1;
            if (half >= points && half <= shown) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, half < shown ? ARMOR_FULL : ARMOR_HALF,
                        g.guiWidth() / 2 - 91 + i * 8, g.guiHeight() - above, 9, 9);
            }
        }
    }

    /** What is seen over an open screen as well. */
    public static void renderOverlay(GuiGraphicsExtractor g, float partial) {
        if (bookFade > 0.0F) {
            renderGains(g, partial);
        }
        ParticleEngine.renderGui(g, partial);
    }

    /** Each point pops up somewhere left of the corner with a flash, then flies into the book, with another one. */
    private static void renderGains(GuiGraphicsExtractor g, float partial) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        GuiUtil.full(g, BOOK, w - 17, h - 17, 16, ARGB.white(bookFade / 40.0F));
        for (Gain gain : GAINS) {
            Random rand = new Random(gain.seed);
            float size = 16.0F;
            float x = w / 4 + rand.nextInt(32);
            float y = h / 3 + rand.nextInt(32);
            float shown = 0.0F;
            if (gain.left < gain.max * 0.66F) {
                float way = (gain.left - partial) / (gain.max * 0.66F);
                size *= way;
                float rise = wave(way / 2.0F) * 0.5F + 0.5F;
                y *= rise;
                x *= (float) Math.sin(rise * Math.PI * 0.5);
            } else {
                shown = gain.max - gain.left + partial;
                float pop = shown / (gain.max * 0.33F);
                if (pop < 0.5F) {
                    size *= pop * 2.0F;
                }
                size *= wave(pop) * 0.5F + 1.5F;
            }
            g.pose().pushMatrix();
            g.pose().translate(w - 12 + rand.nextInt(8) - x, h - 12 + rand.nextInt(8) - y);
            // the pictures of 1.12 lay on their side
            g.pose().rotate((90 - (84 + rand.nextInt(12))) * Mth.DEG_TO_RAD);
            quad(g, RenderPipelines.GUI_TEXTURED, gain.picture, size, 0, 0, 1, GuiUtil.WHITE);
            if (gain.category != null) {
                quad(g, RenderPipelines.GUI_TEXTURED, gain.category, size * 0.75F, 0, 0, 1, GuiUtil.WHITE);
            }
            if (gain.left > gain.max * 0.9F) {
                flash(g, rand, 64.0F * (wave(shown / (gain.max * 0.1F)) * 0.25F + 0.25F));
            }
            if (gain.left < gain.max * 0.1F) {
                flash(g, rand, 32.0F * (wave(1.0F - (gain.left - partial) / (gain.max * 0.1F)) * 0.25F + 0.25F));
            }
            g.pose().popMatrix();
        }
    }

    /** From -1 up to 1 and back again while {@code t} goes from 0 to 1. */
    private static float wave(float t) {
        return (float) Math.sin(t * Math.PI * 2.0 - Math.PI / 2.0);
    }

    private static void flash(GuiGraphicsExtractor g, Random rand, float size) {
        g.pose().rotate(-rand.nextInt(360) * Mth.DEG_TO_RAD);
        int color = ARGB.color(255, 189 + rand.nextInt(67), 64 + rand.nextInt(192));
        quad(g, ParticleEngine.GUI_ADDITIVE, ParticleEngine.TEXTURE, size, rand.nextInt(16), 5, 64, color);
    }

    /** 1.12 UtilsFX.renderQuadCentered: one cell of a picture that is {@code grid} cells wide and tall. */
    private static void quad(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier texture, float size, int u, int v, int grid, int color) {
        g.pose().pushMatrix();
        g.pose().scale(size / 2.0F);
        g.blit(pipeline, texture, -1, -1, u, v, 2, 2, 1, 1, grid, grid, color);
        g.pose().popMatrix();
    }

    /** The Sanity Checker: temporary warp on top, then normal, and permanent at the bottom. */
    private static void renderSanity(GuiGraphicsExtractor g, LocalPlayer player) {
        PlayerWarp warp = ThaumcraftCapabilities.getWarp(player);
        float total = Math.min(100.0F, warp.total());
        float mod = warp.total() > 100 ? 100.0F / warp.total() : 1.0F;
        GuiUtil.rect(g, HUD, 1, 1, 152, 0, 20, 76);
        int gap = (int) ((100.0F - total) / 100.0F * SANITY_H);
        int temporary = (int) (warp.temporary() / 100.0F * SANITY_H * mod);
        int normal = (int) (warp.normal() / 100.0F * SANITY_H * mod);
        // sic: 1.12 made each part as long as everything above it as well, which the parts drawn later cover
        if (warp.temporary() > 0) {
            GuiUtil.rect(g, HUD, 7, 21 + gap, 200, gap, 8, temporary + gap, 0xFFFF80FF);
        }
        if (warp.normal() > 0) {
            GuiUtil.rect(g, HUD, 7, 21 + temporary + gap, 200, temporary + gap, 8, temporary + normal + gap, 0xFFBF00BF);
        }
        if (warp.permanent() > 0) {
            GuiUtil.rect(g, HUD, 7, 21 + temporary + normal + gap, 200, temporary + normal + gap, 8, SANITY_H, 0xFF800080);
        }
        GuiUtil.rect(g, HUD, 1, 1, 176, 0, 20, 76);
        if (total >= 100.0F) { // the lid rattles
            g.pose().pushMatrix();
            g.pose().scale(0.75F, 0.75F);
            g.pose().translate(player.getRandom().nextInt(2), player.getRandom().nextInt(2));
            GuiUtil.rect(g, HUD, 3, 3, 216, 0, 20, 16);
            g.pose().popMatrix();
        }
    }

    /** The vis around, in a dial with the focus in it; sneaking shows the numbers. */
    private static void renderDial(GuiGraphicsExtractor g, LocalPlayer player, ItemStack stack, ICaster caster) {
        ItemStack focus = caster.getFocusStack(stack);
        g.pose().pushMatrix();
        if (ModConfig.DIAL_BOTTOM.get()) {
            g.pose().identity().translate(0.0F, g.guiHeight() - 32);
        }
        g.pose().pushMatrix();
        g.pose().scale(0.5F);
        GuiUtil.rect(g, HUD, 0, 0, 0, 0, 64, 64);
        g.pose().translate(64.0F, 12.0F);
        int vis = (int) aura.vis();
        int level = aura.base() <= 0 ? 0 : (int) (30.0F * vis / aura.base());
        GuiUtil.rect(g, HUD, -4, 35 - level, 104, 0, 8, level, ARGB.color(0.8F, Aspect.ENERGY.getColor()));
        GuiUtil.rect(g, HUD, -8, -3, 72, 0, 16, 42);
        if (player.isShiftKeyDown()) {
            DecimalFormat format = new DecimalFormat("#######.#");
            g.pose().pushMatrix();
            g.pose().rotate(-Mth.HALF_PI);
            GuiUtil.text(g, format.format(vis), -32, -4, 1.0F, GuiUtil.WHITE, false, true);
            g.pose().popMatrix();
            float cost = focus.isEmpty() ? 0.0F : ItemFocus.getVisCost(focus);
            if (cost > 0.0F) {
                GuiUtil.text(g, format.format(cost * caster.getConsumptionModifier(stack, player, false)), -32, 32, 1.0F, GuiUtil.WHITE, true, true);
            }
        }
        g.pose().popMatrix();
        ItemStack picked = caster.getPickedBlock(stack);
        if (!picked.isEmpty()) {
            renderPicked(g, player, picked);
        } else if (!focus.isEmpty()) {
            g.fakeItem(focus, 8, 8);
        }
        g.pose().popMatrix();
    }

    /** 1.12 renderWandTradeHud: the block that the exchange focus lays, and how many of it there are. */
    private static void renderPicked(GuiGraphicsExtractor g, LocalPlayer player, ItemStack picked) {
        g.fakeItem(picked, 8, 8);
        int amount = player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(picked.getItem())).mapToInt(ItemStack::getCount).sum();
        String text = Integer.toString(amount);
        Font font = Minecraft.getInstance().font;
        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate(16.0F, 16.0F - font.lineHeight);
        g.pose().scale(0.5F);
        int left = 16 - font.width(text);
        for (int[] edge : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            g.text(font, text, left + edge[0], 24 + edge[1], 0xFF000000, false);
        }
        g.text(font, text, left, 24, GuiUtil.WHITE, false);
        g.pose().popMatrix();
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
