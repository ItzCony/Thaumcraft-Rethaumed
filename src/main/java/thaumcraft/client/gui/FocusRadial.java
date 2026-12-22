package thaumcraft.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.client.KeyHandler;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.lib.network.FocusChangePayload;

/** Port of the 1.12.2 WandRenderingHandler menu: the foci at hand in a ring, while the key is down. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class FocusRadial {
    private static final Identifier OUTER = GuiUtil.texture("misc/radial");
    private static final Identifier INNER = GuiUtil.texture("misc/radial2");
    private static final int RING_COLOR = 0x80808080;
    private static final float HOVER_SCALE = 1.3F;

    private static SortedMap<String, ItemStack> foci = new TreeMap<>();
    private static final Map<String, Float> SCALES = new HashMap<>();
    private static String hovered = "";
    private static boolean clicked;
    /** From 0 for closed to 1 for open. */
    private static float open;
    private static long lastTime;
    private static boolean wasActive;

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long time = Util.getMillis();
        float passed = time - lastTime;
        lastTime = time;
        if (mc.player == null || mc.options.hideGui || !KeyHandler.radialActive && open <= 0.0F) {
            return;
        }
        if (KeyHandler.radialActive) {
            if (mc.screen != null) {
                KeyHandler.radialActive = false;
                KeyHandler.radialLock = true;
                return;
            }
            if (open == 0.0F) {
                foci = CasterManager.getFoci(mc.player);
                SCALES.clear();
                hovered = "";
                clicked = false;
                if (!foci.isEmpty()) {
                    mc.mouseHandler.releaseMouse();
                }
            }
        } else if (mc.screen == null && wasActive) {
            mc.mouseHandler.grabMouse();
        }
        draw(g, mc, delta.getGameTimeDeltaPartialTick(false));
        if (!hovered.isEmpty() && !KeyHandler.radialActive && !KeyHandler.radialLock) {
            choose();
        }
        for (String key : foci.keySet()) {
            float scale = SCALES.getOrDefault(key, 1.0F);
            SCALES.put(key, key.equals(hovered) ? Math.min(HOVER_SCALE, scale + passed / 150.0F) : Math.max(1.0F, scale - passed / 250.0F));
        }
        open = Math.min(1.0F, open + (KeyHandler.radialActive ? passed : -passed) / 150.0F);
        if (open < 0.0F) {
            open = 0.0F;
            KeyHandler.radialLock = false;
        }
        wasActive = KeyHandler.radialActive;
    }

    /** The gauges are hidden while the mouse is free for the ring. */
    static boolean hasMouse() {
        return KeyHandler.radialActive && !foci.isEmpty();
    }

    private static void choose() {
        KeyHandler.radialLock = true;
        ClientPacketDistributor.sendToServer(new FocusChangePayload(hovered));
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, float partial) {
        ItemStack stack = mc.player.getMainHandItem().getItem() instanceof ICaster ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
        if (!(stack.getItem() instanceof ICaster caster) || foci.isEmpty()) {
            return;
        }
        double mouseX = mc.mouseHandler.getScaledXPos(mc.getWindow()) - g.guiWidth() / 2.0;
        double mouseY = mc.mouseHandler.getScaledYPos(mc.getWindow()) - g.guiHeight() / 2.0;
        ItemStack pointed = ItemStack.EMPTY;
        float width = 16.0F + foci.size() * 2.5F;
        float angle = (partial + mc.player.tickCount % 720 / 2.0F) * Mth.DEG_TO_RAD;
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2, g.guiHeight() / 2);
        ring(g, OUTER, width * 2.75F * open, angle);
        ring(g, INNER, width * 2.55F * open, -angle);
        ItemStack held = caster.getFocusStack(stack);
        if (!held.isEmpty()) {
            g.fakeItem(held, -8, -8);
            if (isOver(mouseX, mouseY)) {
                pointed = held;
            }
        }
        g.pose().scale(open);
        float turn = -90.0F * open;
        for (Map.Entry<String, ItemStack> focus : foci.entrySet()) {
            double x = Mth.cos(turn * Mth.DEG_TO_RAD) * width;
            double y = Mth.sin(turn * Mth.DEG_TO_RAD) * width;
            turn += 360.0F / foci.size();
            g.pose().pushMatrix();
            g.pose().translate((int) x, (int) y);
            g.pose().scale(SCALES.getOrDefault(focus.getKey(), 1.0F));
            g.fakeItem(focus.getValue(), -8, -8);
            g.pose().popMatrix();
            if (KeyHandler.radialLock || !KeyHandler.radialActive) {
                continue;
            }
            if (isOver(mouseX - x, mouseY - y)) {
                hovered = focus.getKey();
                pointed = focus.getValue();
                if (clicked) {
                    KeyHandler.radialActive = false;
                    choose();
                }
            } else if (hovered.equals(focus.getKey())) {
                hovered = "";
            }
        }
        clicked = false;
        g.pose().popMatrix();
        if (!pointed.isEmpty()) {
            List<ClientTooltipComponent> lines = Screen.getTooltipFromItem(mc, pointed).stream().map(Component::getVisualOrderText)
                    .map(ClientTooltipComponent::create).toList();
            g.tooltip(mc.font, lines, -4, 20, DefaultTooltipPositioner.INSTANCE, null);
        }
    }

    private static void ring(GuiGraphicsExtractor g, Identifier texture, float size, float angle) {
        g.pose().pushMatrix();
        g.pose().rotate(angle);
        g.pose().scale(size / 2.0F);
        GuiUtil.full(g, texture, -1, -1, 2, RING_COLOR);
        g.pose().popMatrix();
    }

    private static boolean isOver(double x, double y) {
        return Math.abs((int) x) <= 10 && Math.abs((int) y) <= 10;
    }

    /** Clicks are for the menu while it is open. */
    @SubscribeEvent
    static void onMouse(InputEvent.MouseButton.Pre event) {
        if (hasMouse() && Minecraft.getInstance().screen == null) {
            clicked |= event.getButton() == InputConstants.MOUSE_BUTTON_LEFT && event.getAction() == InputConstants.PRESS;
            event.setCanceled(true);
        }
    }

    private FocusRadial() {}
}
