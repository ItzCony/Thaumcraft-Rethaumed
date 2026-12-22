package thaumcraft.api.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Equipment with it shows what is in aspect containers and the like. */
public interface IGoggles {
    boolean showIngamePopups(ItemStack stack, LivingEntity user);
}
