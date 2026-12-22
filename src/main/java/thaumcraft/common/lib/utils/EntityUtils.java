package thaumcraft.common.lib.utils;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.items.IGoggles;

/** Port of the parts of 1.12.2 EntityUtils that have no home of their own. */
public final class EntityUtils {
    /** Goggles work worn, as a bauble too, and in the main hand. */
    public static boolean hasGoggles(@Nullable Player player) {
        if (player != null) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                ItemStack stack = player.getItemBySlot(slot);
                if (slot != EquipmentSlot.OFFHAND && stack.getItem() instanceof IGoggles goggles && goggles.showIngamePopups(stack, player)) {
                    return true;
                }
            }
            for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
                if (stack.getItem() instanceof IGoggles goggles && goggles.showIngamePopups(stack, player)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Who not to hurt: oneself, passengers, allies, pets, and players where they may not fight. */
    public static boolean isFriendly(Entity source, Entity target) {
        return source == target || source.hasIndirectPassenger(target) || source.isAlliedTo(target)
                || target instanceof OwnableEntity pet && pet.getOwner() == source
                || target instanceof Player && target.level() instanceof ServerLevel level && !level.isPvpAllowed();
    }

    private EntityUtils() {}
}
