package thaumcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.network.BaublesInventoryPayload;
import thaumcraft.common.lib.network.ItemKeyPayload;

/** Port of 1.12.2 KeyHandler. TODO(casters): the key that changes the focus. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class KeyHandler {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, Thaumcraft.MODID));
    /** The name was never translated. */
    private static final KeyMapping MISC_TOGGLE = new KeyMapping("Misc Caster Toggle", InputConstants.KEY_G, CATEGORY);

    /** The key of the mod Baubles. */
    public static final KeyMapping BAUBLES = new KeyMapping("keybind.baublesinventory", InputConstants.KEY_B, KeyMapping.Category.INVENTORY);

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(MISC_TOGGLE);
        event.register(BAUBLES);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        while (MISC_TOGGLE.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ItemKeyPayload(ItemKeyPayload.MISC_TOGGLE));
        }
        while (BAUBLES.consumeClick()) {
            ClientPacketDistributor.sendToServer(new BaublesInventoryPayload(true));
        }
    }

    private KeyHandler() {}
}
