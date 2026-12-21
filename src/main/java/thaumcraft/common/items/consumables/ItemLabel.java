package thaumcraft.common.items.consumables;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.blocks.ILabelable;

/** Port of 1.12.2 ItemLabel: blank, or marked with an aspect. */
public class ItemLabel extends Item implements IEssentiaContainerItem {
    public ItemLabel(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return this.getAspects(stack) == null ? super.getName(stack) : Component.translatable(this.getDescriptionId() + ".filled");
    }

    @Override
    public boolean ignoreContainedAspects() {
        return true;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockState(context.getClickedPos()).getBlock() instanceof ILabelable block)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && block.applyLabel(player, context.getClickedPos(), context.getClickedFace(), stack)) {
            stack.consume(1, player);
        }

        return InteractionResult.SUCCESS;
    }
}
