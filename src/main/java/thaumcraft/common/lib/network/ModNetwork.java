package thaumcraft.common.lib.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;

/** Payload registration (replaces the 1.12 SimpleNetworkWrapper in PacketHandler). */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ModNetwork {
    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(SyncAspectsPayload.TYPE, SyncAspectsPayload.STREAM_CODEC,
                        (payload, context) -> ThaumcraftCraftingManager.setObjectTags(payload.tags()));
    }

    private ModNetwork() {}
}
