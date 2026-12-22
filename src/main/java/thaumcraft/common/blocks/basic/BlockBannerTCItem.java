package thaumcraft.common.blocks.basic;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 BlockBannerTCItem: tells which aspect is painted on it. */
public class BlockBannerTCItem extends BlockItem {
    public BlockBannerTCItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        Aspect aspect = stack.get(ModDataComponents.ASPECT_FILTER);
        if (aspect != null) {
            builder.accept(Component.literal(aspect.getName()));
        }
        super.appendHoverText(stack, context, display, builder, flag);
    }
}
