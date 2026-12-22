package thaumcraft.common.items.consumables;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.common.entities.projectile.EntityCausalityCollapser;

/** Port of 1.12.2 ItemCausalityCollapser: thrown at flux rifts. */
public class ItemCausalityCollapser extends Item {
    public ItemCausalityCollapser(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.playSound(SoundEvents.EGG_THROW, 0.3F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation((l, owner, item) -> new EntityCausalityCollapser(l, owner), server, stack, player,
                    -5.0F, 0.8F, 2.0F);
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
