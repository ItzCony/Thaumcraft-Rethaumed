package thaumcraft.api.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Equipment with it reveals the nodes of the aura. */
public interface IRevealer {
    boolean showNodes(ItemStack stack, LivingEntity user);
}
