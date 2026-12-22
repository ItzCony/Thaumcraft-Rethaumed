package thaumcraft.common.lib.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CraftingEvents, the anvil. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class CraftingEvents {
    private CraftingEvents() {}

    /** No anvil repairs a primordial pearl. */
    @SubscribeEvent
    static void onAnvil(AnvilUpdateEvent event) {
        if (event.getLeft().is(ModItems.PRIMORDIAL_PEARL.get()) || event.getRight().is(ModItems.PRIMORDIAL_PEARL.get())) {
            event.setCanceled(true);
        }
    }
}
