package thaumcraft.common.lib.events;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.items.consumables.ItemLabel;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CraftingEvents, the anvil. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class CraftingEvents {
    /** Marking a label does not use the phial up. */
    @SubscribeEvent
    static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getCrafting().getItem() instanceof ItemLabel label) || label.getAspects(event.getCrafting()) == null) {
            return;
        }
        for (int slot = 0; slot < event.getInventory().getContainerSize(); slot++) {
            ItemStack stack = event.getInventory().getItem(slot);
            if (stack.getItem() instanceof ItemPhial) {
                stack.grow(1); // the grid takes one away right after
            }
        }
    }

    private CraftingEvents() {}

    /** No anvil repairs a primordial pearl. */
    @SubscribeEvent
    static void onAnvil(AnvilUpdateEvent event) {
        if (event.getLeft().is(ModItems.PRIMORDIAL_PEARL.get()) || event.getRight().is(ModItems.PRIMORDIAL_PEARL.get())) {
            event.setCanceled(true);
        }
    }
}
