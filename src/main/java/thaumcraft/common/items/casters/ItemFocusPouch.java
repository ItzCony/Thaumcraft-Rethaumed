package thaumcraft.common.items.casters;

import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.common.container.ContainerFocusPouch;
import thaumcraft.common.items.baubles.ItemBauble;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ItemFocusPouch: holds foci for the gauntlet, in the hand, the pack or as a belt. */
public class ItemFocusPouch extends ItemBauble {
    public static final int SLOTS = 18;

    public ItemFocusPouch(Properties properties) {
        super(properties, BaubleType.BELT);
    }

    /** sic: only the one in the main hand opens. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerFocusPouch(id, inventory), Component.empty()));
        }
        return InteractionResult.PASS;
    }

    public static NonNullList<ItemStack> getInventory(ItemStack stack) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        stack.getOrDefault(ModDataComponents.FOCI.get(), ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void setInventory(ItemStack stack, NonNullList<ItemStack> items) {
        stack.set(ModDataComponents.FOCI.get(), ItemContainerContents.fromItems(items));
    }
}
