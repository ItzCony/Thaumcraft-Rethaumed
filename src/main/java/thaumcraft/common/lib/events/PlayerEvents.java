package thaumcraft.common.lib.events;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.common.items.armor.ItemBootsTraveller;

/** Port of 1.12.2 PlayerEvents, the parts about ported equipment. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class PlayerEvents {
    private PlayerEvents() {}

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Pre event) {
        ItemBootsTraveller.tick(event.getEntity());
    }

    @SubscribeEvent
    static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && ItemBootsTraveller.isCharged(player)) {
            player.addDeltaMovement(new Vec3(0.0, 0.275, 0.0));
        }
    }

    /** Not cancelled: a fall without damage still hurt in 1.12. */
    @SubscribeEvent
    static void onFall(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FALL) && event.getEntity() instanceof Player player && ItemBootsTraveller.isWorn(player)) {
            float amount = event.getAmount() / 2.0F - 1.0F;
            event.setAmount(amount < 1.0F ? 0.0F : amount);
        }
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        int charge = RechargeHelper.getCharge(event.getItemStack());
        if (charge >= 0) {
            event.getToolTip().add(Component.translatable("tc.charge").append(" " + charge).withStyle(ChatFormatting.YELLOW));
        }
    }
}
