package thaumcraft.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.api.research.ItemRef;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.init.ModConfig;

/** The drawing helpers of 1.12.2 UtilsFX and Gui that the Thaumonomicon and the HUD share. */
public final class GuiUtil {
    public static final int WHITE = 0xFFFFFFFF;
    private static final Identifier EFFECT = texture("foci/_effect");
    private static final Identifier MEDIUM = texture("foci/_medium");
    /** What stands before the key of a focus element that is the icon of a research. */
    private static final String FOCUS_ICON = "focus:";
    private static final Identifier NODES = texture("misc/auranodes");

    public static Identifier texture(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/" + path + ".png");
    }

    /** 1.12 drawTexturedModalRect: a piece of a 256x256 texture. */
    public static void rect(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w, h, 256, 256, color);
    }

    public static void rect(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h) {
        rect(g, tex, x, y, u, v, w, h, WHITE);
    }

    /** The same, with an additive blend (MOJANG_LOGO is the vanilla GUI pipeline that has it). */
    public static void glow(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h, int color) {
        g.blit(RenderPipelines.MOJANG_LOGO, tex, x, y, u, v, w, h, 256, 256, color);
    }

    /** 1.12 drawTexturedQuadFull: the whole texture on {@code size} pixels. */
    public static void full(GuiGraphicsExtractor g, Identifier tex, int x, int y, int size, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0F, 0.0F, size, size, size, size, color);
    }

    /** The pulsing arrows. */
    public static void bobbing(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h) {
        float bob = 1.1F + Mth.sin(Minecraft.getInstance().player.tickCount / 3.0F) * 0.2F;
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2.0F, y + h / 2.0F);
        g.pose().scale(bob);
        rect(g, tex, -w / 2, -h / 2, u, v, w, h);
        g.pose().popMatrix();
    }

    /** Text scaled around its left end, or its middle when {@code centered}. */
    public static void text(GuiGraphicsExtractor g, String text, float x, float y, float scale, int color, boolean centered, boolean shadow) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        g.text(font, text, centered ? -font.width(text) / 2 : 0, 0, color, shadow);
        g.pose().popMatrix();
    }

    /** 1.12 drawTag: an aspect in its colour, with the amount when there is one. */
    public static void aspect(GuiGraphicsExtractor g, Aspect aspect, int x, int y, int amount) {
        full(g, aspect.getImage(), x, y, 16, ARGB.opaque(aspect.getColor()));
        if (amount > 0) {
            String s = Integer.toString(amount);
            float scale = ModConfig.LARGE_TAG_TEXT.get() ? 1.0F : 0.5F;
            text(g, s, x + 16 - Minecraft.getInstance().font.width(s) / 2.0F, y + 11.5F, scale, WHITE, false, true);
        }
    }

    public static List<Component> aspectTip(Aspect aspect) {
        return List.of(Component.literal(aspect.getName()), aspect.getLocalizedDescription().copy().withStyle(s -> s.withColor(0xAAAAAA)));
    }

    /** The purple swirl around forbidden knowledge. */
    public static void forbidden(GuiGraphicsExtractor g, int x, int y) {
        int frame = Minecraft.getInstance().player.tickCount % 32;
        g.blit(RenderPipelines.MOJANG_LOGO, NODES, x - 45, y - 45, frame * 90.0F, 5 * 90.0F, 90, 90, 32 * 90, 32 * 90, 0xE5540070);
    }

    /** Which of {@code size} things to show now; {@code offset} keeps neighbours from changing in step. */
    public static int cycle(int size, int offset) {
        return size == 0 ? 0 : (int) ((Util.getMillis() / 1000L + offset) % size);
    }

    /** 1.12 drawResearchIcon. Strips of frames are animated. */
    public static void researchIcon(GuiGraphicsExtractor g, ResearchEntry entry, int x, int y, boolean dark) {
        String icon = entry.icons().get(cycle(entry.icons().size(), 0));
        if (icon.startsWith(FOCUS_ICON)) {
            if (FocusEngine.getElement(icon.substring(FOCUS_ICON.length())) instanceof FocusNode node) {
                focusPart(g, node, x + 8, y + 8, 24.0F, false);
            }
            return;
        }
        if (!icon.endsWith(".png")) {
            List<ItemStack> stacks = ItemRef.stacks(icon);
            if (!stacks.isEmpty()) {
                g.fakeItem(stacks.get(cycle(stacks.size(), 0)), x, y);
            }
            return;
        }
        Identifier tex = Identifier.parse(icon);
        var view = Minecraft.getInstance().getTextureManager().getTexture(tex).getTextureView();
        int w = view.getWidth(0);
        int h = view.getHeight(0);
        int color = dark ? 0xFF333333 : WHITE;
        int across = Math.max(1, w / h);
        int down = Math.max(1, h / w);
        int frame = (int) (Util.getMillis() / 150L % (across * down));
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, across > 1 ? frame * 16.0F : 0.0F, down > 1 ? frame * 16.0F : 0.0F,
                16, 16, 16 * across, 16 * down, color);
    }

    /** 1.12 GuiFocalManipulator.drawPart: a focus element in the frame of its kind, placed by its middle. */
    public static void focusPart(GuiGraphicsExtractor g, FocusNode node, int x, int y, float scale, boolean hovered) {
        IFocusElement.EnumUnitType type = node.getType();
        int more = hovered ? 2 : 0;
        if (type == IFocusElement.EnumUnitType.MOD) {
            scale *= 2.0F;
        } else {
            centered(g, type == IFocusElement.EnumUnitType.EFFECT ? EFFECT : MEDIUM, x, y, scale * 0.9F + more,
                    ARGB.opaque(FocusEngine.getElementColor(node.getKey())));
        }
        centered(g, FocusEngine.getElementIcon(node.getKey()), x, y, scale / 2.0F + more, WHITE);
    }

    private static void centered(GuiGraphicsExtractor g, Identifier tex, int x, int y, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 16.0F);
        full(g, tex, -8, -8, 16, color);
        g.pose().popMatrix();
    }

    public static boolean inside(int x, int y, int w, int h, double mx, double my) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public static void play(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().player.playSound(sound, volume, pitch);
    }

    private GuiUtil() {}
}
