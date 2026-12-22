package thaumcraft.common.items.curios;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import thaumcraft.common.lib.utils.LootBags;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemLootBag. TODO(champions, mobs): champions and bosses drop them. */
public class ItemLootBag extends Item {
    private final int rarity;

    public ItemLootBag(int rarity, Properties properties) {
        super(properties);
        this.rarity = rarity;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tc.lootbag"));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            int count = 8 + level.getRandom().nextInt(5);
            for (int a = 0; a < count; a++) {
                level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(),
                        LootBags.generate(this.rarity, level.getRandom(), server.registryAccess())));
            }
        }
        player.playSound(ModSounds.COINS.get(), 0.75F, 1.0F);
        player.getItemInHand(hand).shrink(1);
        return InteractionResult.SUCCESS;
    }
}
