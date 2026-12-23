package thaumcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.lib.network.BaublesInventoryPayload;
import thaumcraft.common.lib.network.FocusChangePayload;
import thaumcraft.common.lib.network.ItemKeyPayload;

/** Port of 1.12.2 KeyHandler. It also sent a key for the golem bell, which the server never answered. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class KeyHandler {
    /** Whether the ring of foci is wanted; locked once something was chosen, until the key goes down again. */
    public static boolean radialActive;
    public static boolean radialLock;
    private static boolean focusKeyWasDown;

    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, Thaumcraft.MODID));
    /** The name was never translated. */
    private static final KeyMapping MISC_TOGGLE = new KeyMapping("Misc Caster Toggle", InputConstants.KEY_G, CATEGORY);
    private static final KeyMapping CHANGE_FOCUS = new KeyMapping("Change Caster Focus", InputConstants.KEY_F, CATEGORY);

    /** The key of the mod Baubles. */
    public static final KeyMapping BAUBLES = new KeyMapping("keybind.baublesinventory", InputConstants.KEY_B, KeyMapping.Category.INVENTORY);

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(MISC_TOGGLE);
        event.register(CHANGE_FOCUS);
        event.register(BAUBLES);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        tickFocusKey(Minecraft.getInstance());
        while (MISC_TOGGLE.consumeClick()) {
            Window window = Minecraft.getInstance().getWindow();
            int mod = InputConstants.isKeyDown(window, InputConstants.KEY_LCONTROL) ? 1 : InputConstants.isKeyDown(window, InputConstants.KEY_LSHIFT) ? 2 : 0;
            ClientPacketDistributor.sendToServer(new ItemKeyPayload(ItemKeyPayload.MISC_TOGGLE, mod));
        }
        while (BAUBLES.consumeClick()) {
            ClientPacketDistributor.sendToServer(new BaublesInventoryPayload(true));
        }
    }

    private static void tickFocusKey(Minecraft mc) {
        if (!CHANGE_FOCUS.isDown()) {
            radialActive = false;
            focusKeyWasDown = false;
        } else if (mc.player != null && mc.screen == null && mc.mouseHandler.isMouseGrabbed()) {
            if (!focusKeyWasDown) {
                radialLock = false;
            }
            focusKeyWasDown = true;
            if (!radialLock && (mc.player.getMainHandItem().getItem() instanceof ICaster || mc.player.getOffhandItem().getItem() instanceof ICaster)) {
                if (mc.player.isShiftKeyDown()) {
                    ClientPacketDistributor.sendToServer(new FocusChangePayload(CasterManager.REMOVE));
                } else {
                    radialActive = true;
                }
            }
        }
    }

    private KeyHandler() {}
}
