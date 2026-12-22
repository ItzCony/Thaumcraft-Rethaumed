package thaumcraft.api.items;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 RechargeHelper: the vis stored in {@link IRechargable} items. */
public final class RechargeHelper {
    /** Moves up to {@code amount} vis from the aura into the item and returns how much. */
    public static float rechargeItem(Level level, ItemStack stack, BlockPos pos, @Nullable Player player, int amount) {
        if (!(stack.getItem() instanceof IRechargable item) || player != null && AuraHelper.shouldPreserveAura(level, player, pos)) {
            return 0.0F;
        }
        amount = Math.min(amount, item.getMaxCharge(stack, player) - getCharge(stack));
        int drained = (int) AuraHelper.drainVis(level, pos, amount, false);
        if (drained > 0) {
            addCharge(stack, player, drained);
        }
        return Math.max(drained, 0);
    }

    /** Charges the item out of nothing. */
    public static float rechargeItemBlindly(ItemStack stack, @Nullable Player player, int amount) {
        if (!(stack.getItem() instanceof IRechargable item)) {
            return 0.0F;
        }
        amount = Math.min(amount, item.getMaxCharge(stack, player) - getCharge(stack));
        if (amount > 0) {
            addCharge(stack, player, amount);
        }
        return amount;
    }

    private static void addCharge(ItemStack stack, @Nullable LivingEntity user, int amount) {
        if (stack.getItem() instanceof IRechargable item) {
            stack.set(ModDataComponents.CHARGE.get(), Math.min(item.getMaxCharge(stack, user), amount + getCharge(stack)));
        }
    }

    /** -1 for what can not be charged. */
    public static int getCharge(ItemStack stack) {
        return stack.getItem() instanceof IRechargable ? stack.getOrDefault(ModDataComponents.CHARGE.get(), 0) : -1;
    }

    public static float getChargePercentage(ItemStack stack, @Nullable Player player) {
        return stack.getItem() instanceof IRechargable item ? (float) getCharge(stack) / item.getMaxCharge(stack, player) : -1.0F;
    }

    /** All or nothing. */
    public static boolean consumeCharge(ItemStack stack, LivingEntity user, int amount) {
        int charge = getCharge(stack);
        if (charge < amount) {
            return false;
        }
        stack.set(ModDataComponents.CHARGE.get(), charge - amount);
        return true;
    }

    private RechargeHelper() {}
}
