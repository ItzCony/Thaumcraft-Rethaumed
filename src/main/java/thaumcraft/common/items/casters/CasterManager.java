package thaumcraft.common.items.casters;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 CasterManager. TODO(casters): cooldowns and foci. */
public final class CasterManager {
    /** The part of the vis that worn gear saves; less than nothing for who suffers from vis exhaustion. */
    public static float getTotalVisDiscount(Player player) {
        int total = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = player.getItemBySlot(slot);
            if (slot.isArmor() && stack.getItem() instanceof IVisDiscountGear gear) {
                total += gear.getVisDiscount(stack, player);
            }
        }
        for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
            if (stack.getItem() instanceof IVisDiscountGear gear) {
                total += gear.getVisDiscount(stack, player);
            }
        }
        MobEffectInstance exhaust = player.getEffect(ModMobEffects.VIS_EXHAUST);
        MobEffectInstance infectious = player.getEffect(ModMobEffects.INFECTIOUS_VIS_EXHAUST);
        if (exhaust != null || infectious != null) {
            total -= (Math.max(exhaust == null ? 0 : exhaust.getAmplifier(), infectious == null ? 0 : infectious.getAmplifier()) + 1) * 10;
        }
        return total / 100.0F;
    }

    private CasterManager() {}
}
