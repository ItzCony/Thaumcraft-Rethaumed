package thaumcraft.common.items.consumables;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemSanitySoap: washes away some warp, more of it with warp ward and in purifying fluid. */
public class ItemSanitySoap extends Item {
    private static final int DURATION = 100;
    private static final int ENOUGH = 95;

    public ItemSanitySoap(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return DURATION;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BLOCK;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (DURATION - remaining > ENOUGH) {
            user.releaseUsingItem();
        }
        if (level.isClientSide()) {
            RandomSource random = level.getRandom();
            if (random.nextFloat() < 0.2F) {
                level.playLocalSound(user.getX(), user.getY(), user.getZ(), SoundEvents.CHORUS_FLOWER_DEATH, SoundSource.PLAYERS, 0.1F,
                        1.5F + random.nextFloat() * 0.2F, false);
            }
            bubbles(user, random, 10, 1.0F, 0.8F);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (DURATION - remaining <= ENOUGH || !(user instanceof Player)) {
            return false;
        }
        stack.shrink(1);
        if (user instanceof ServerPlayer player) {
            int amount = 1;
            if (player.hasEffect(ModMobEffects.WARP_WARD)) {
                amount++;
            }
            if (level.getBlockState(player.blockPosition()).is(ModBlocks.PURIFYING_FLUID)) {
                amount++;
            }
            if (ThaumcraftCapabilities.getWarp(player).get(WarpType.NORMAL) > 0) {
                WarpEvents.addWarp(player, WarpType.NORMAL, -amount);
            }
            int temporary = ThaumcraftCapabilities.getWarp(player).get(WarpType.TEMPORARY);
            if (temporary > 0) {
                WarpEvents.addWarp(player, WarpType.TEMPORARY, -temporary);
            }
        } else {
            level.playLocalSound(user.getX(), user.getY(), user.getZ(), ModSounds.CRAFTSTART.get(), SoundSource.PLAYERS, 0.25F, 1.0F, false);
            bubbles(user, level.getRandom(), 40, 1.5F, 0.7F);
        }
        return true;
    }

    private static void bubbles(LivingEntity user, RandomSource random, int count, float spread, float green) {
        for (int i = 0; i < count; i++) {
            FXDispatcher.INSTANCE.crucibleBubble((float) user.getX() - 0.5F + random.nextFloat() * spread,
                    (float) user.getY() + random.nextFloat() * user.getBbHeight(), (float) user.getZ() - 0.5F + random.nextFloat() * spread,
                    1.0F, green, 0.9F);
        }
    }
}
