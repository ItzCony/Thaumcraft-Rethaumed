package thaumcraft.api.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IRechargable: an item that stores vis, see {@link RechargeHelper}. */
public interface IRechargable {
    int getMaxCharge(ItemStack stack, @Nullable LivingEntity user);

    EnumChargeDisplay showInHud(ItemStack stack, @Nullable LivingEntity user);

    enum EnumChargeDisplay {
        NEVER,
        NORMAL,
        PERIODIC
    }
}
