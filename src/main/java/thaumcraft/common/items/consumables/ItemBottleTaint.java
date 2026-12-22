package thaumcraft.common.items.consumables;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.common.entities.projectile.EntityBottleTaint;

/** Port of 1.12.2 ItemBottleTaint. */
public class ItemBottleTaint extends Item {
    public ItemBottleTaint(Properties properties) {
        super(properties.stacksTo(8));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(player, player.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide()) {
            EntityBottleTaint bottle = new EntityBottleTaint(level, player, stack);
            bottle.shootFromRotation(player, player.getXRot(), player.getYRot(), -5.0F, 0.66F, 1.0F);
            level.addFreshEntity(bottle);
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
