package thaumcraft.common.items.baubles;

import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.items.RechargeHelper;

/** Port of 1.12.2 ItemAmuletVis: moves vis from the aura into the hotbar, then the baubles, then the armor. */
public class ItemAmuletVis extends ItemBauble {
    private final int period;

    /** @param period ticks for one vis */
    public ItemAmuletVis(Properties properties, int period) {
        super(properties, BaubleType.AMULET);
        this.period = period;
    }

    @Override
    public void onWornTick(ItemStack stack, Player player) {
        if (player.level().isClientSide() || player.tickCount % this.period != 0) {
            return;
        }
        Stream.of(IntStream.range(0, Inventory.getSelectionSize()).mapToObj(player.getInventory()::getItem),
                        BaublesApi.getBaubles(player).getItems().stream(),
                        Stream.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD).map(player::getItemBySlot))
                .flatMap(stacks -> stacks)
                .anyMatch(item -> RechargeHelper.rechargeItem(player.level(), item, player.blockPosition(), player, 1) > 0.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.amulet_vis.text").withStyle(ChatFormatting.AQUA));
    }
}
