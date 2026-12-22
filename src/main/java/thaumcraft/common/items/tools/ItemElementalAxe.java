package thaumcraft.common.items.tools;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 ItemElementalAxe: held up, it draws in the items that lie around. */
public class ItemElementalAxe extends AxeItem {
    private static final double RANGE = 10.0;

    public ItemElementalAxe(Properties properties) {
        super(ThaumcraftMaterials.TOOLMAT_ELEMENTAL, 5.0F, -3.0F, properties);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        RandomSource rand = level.getRandom();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, user.getBoundingBox().inflate(RANGE))) {
            // sic: half the height is added, so things are drawn to below the feet and only the lift makes up for it
            Vec3 way = item.position().subtract(user.position()).add(0.0, user.getBbHeight() / 2.0F, 0.0).normalize().scale(0.3);
            Vec3 speed = item.getDeltaMovement().subtract(way.x, way.y - 0.1, way.z);
            item.setDeltaMovement(Mth.clamp(speed.x, -0.25, 0.25), Mth.clamp(speed.y, -0.25, 0.25), Mth.clamp(speed.z, -0.25, 0.25));
            if (level.isClientSide()) {
                FXDispatcher.INSTANCE.crucibleBubble(
                        (float) item.getX() + (rand.nextFloat() - rand.nextFloat()) * 0.2F,
                        (float) item.getY() + item.getBbHeight() + (rand.nextFloat() - rand.nextFloat()) * 0.2F,
                        (float) item.getZ() + (rand.nextFloat() - rand.nextFloat()) * 0.2F,
                        0.33F, 0.33F, 1.0F);
            }
        }
    }
}
