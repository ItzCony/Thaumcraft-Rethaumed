package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.items.IWarpingGear;

/** What all things of void metal have in common in 1.12.2: they mend themselves, sap who they hit and warp who has them. */
public interface VoidGear extends IWarpingGear {
    @Override
    default int getWarp(ItemStack stack, @Nullable Player player) {
        return 1;
    }

    /** One point of damage per second, anywhere in the inventory. */
    static void mend(ItemStack stack, ServerLevel level, Entity owner) {
        if (stack.isDamaged() && owner.tickCount % 20 == 0 && owner instanceof Player player) {
            stack.hurtAndBreak(-1, level, player, item -> {});
        }
    }

    static void sap(LivingEntity attacker, Entity target, int ticks) {
        if (attacker.level() instanceof ServerLevel level && target instanceof LivingEntity living
                && (!(target instanceof Player) || level.isPvpAllowed())) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks));
        }
    }
}
