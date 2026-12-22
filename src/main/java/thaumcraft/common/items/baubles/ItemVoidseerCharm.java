package thaumcraft.common.items.baubles;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.items.IWarpingGear;

/** Port of 1.12.2 ItemVoidseerCharm: the more permanent warp its wearer has, the more vis it saves and the more it warps. */
public class ItemVoidseerCharm extends ItemBauble implements IWarpingGear {
    public ItemVoidseerCharm(Properties properties) {
        super(properties, BaubleType.CHARM);
    }

    @Override
    public int getVisDiscount(ItemStack stack, @Nullable Player player) {
        return player == null ? 0 : (int) (Math.min(100, ThaumcraftCapabilities.getWarp(player).get(WarpType.PERMANENT)) / 100.0F * 25.0F);
    }

    @Override
    public int getWarp(ItemStack stack, @Nullable Player player) {
        return this.getVisDiscount(stack, player) / 5;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.voidseer_charm.text").withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.ITALIC));
    }
}
