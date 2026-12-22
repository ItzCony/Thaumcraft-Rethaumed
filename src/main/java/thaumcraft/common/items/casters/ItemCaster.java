package thaumcraft.common.items.casters;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import thaumcraft.api.casters.IInteractWithCaster;

/**
 * Port of 1.12.2 ItemCaster (the gauntlets). TODO(casters): foci, casting, vis discount and the aura display; so far it
 * only operates devices such as the runic matrix.
 */
public class ItemCaster extends Item {
    public ItemCaster(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof IInteractWithCaster device)) {
            return InteractionResult.PASS;
        }
        return device.onCasterRightClick(context.getLevel(), stack, player, context.getClickedPos(), context.getClickedFace(), context.getHand())
                ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
