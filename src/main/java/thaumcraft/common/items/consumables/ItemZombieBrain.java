package thaumcraft.common.items.consumables;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 ItemZombieBrain: eating it is not good for one's mind. */
public class ItemZombieBrain extends Item {
    public ItemZombieBrain(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            if (level.getRandom().nextFloat() < 0.1F) {
                WarpEvents.addWarp(player, WarpType.NORMAL, 1);
            } else {
                WarpEvents.addWarp(player, WarpType.TEMPORARY, 1 + level.getRandom().nextInt(3));
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
