package thaumcraft.api.baubles;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import thaumcraft.common.container.BaublesContainer;
import thaumcraft.init.ModAttachments;

/** Port of BaublesApi of Baubles 1.5.2. */
public final class BaublesApi {
    public static BaublesContainer getBaubles(Player player) {
        return player.getData(ModAttachments.BAUBLES);
    }

    /** The first slot with such an item, -1 when there is none. */
    public static int isBaubleEquipped(Player player, Item bauble) {
        BaublesContainer baubles = getBaubles(player);
        for (int slot = 0; slot < BaublesContainer.SLOTS; slot++) {
            if (baubles.getItem(slot).is(bauble)) {
                return slot;
            }
        }
        return -1;
    }

    private BaublesApi() {}
}
