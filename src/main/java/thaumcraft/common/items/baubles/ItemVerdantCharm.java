package thaumcraft.common.items.baubles;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.api.items.IRechargable;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 ItemVerdantCharm: cures wither, poison and flux taint. Its other kinds heal, or feed and give breath. */
public class ItemVerdantCharm extends ItemBauble implements IRechargable {
    public static final int LIFE = 1;
    public static final int SUSTAIN = 2;

    public ItemVerdantCharm(Properties properties) {
        super(properties, BaubleType.CHARM);
    }

    private static int kind(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHARM_TYPE.get(), 0);
    }

    @Override
    public void onWornTick(ItemStack stack, Player player) {
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        if (player.hasEffect(MobEffects.WITHER) && RechargeHelper.consumeCharge(stack, player, 20)) {
            player.removeEffect(MobEffects.WITHER);
        } else if (player.hasEffect(MobEffects.POISON) && RechargeHelper.consumeCharge(stack, player, 10)) {
            player.removeEffect(MobEffects.POISON);
        } else if (player.hasEffect(ModMobEffects.FLUX_TAINT) && RechargeHelper.consumeCharge(stack, player, 5)) {
            player.removeEffect(ModMobEffects.FLUX_TAINT);
        } else if (kind(stack) == LIFE && player.getHealth() < player.getMaxHealth() && RechargeHelper.consumeCharge(stack, player, 5)) {
            player.heal(1.0F);
        } else if (kind(stack) == SUSTAIN) {
            if (player.getAirSupply() < 100 && RechargeHelper.consumeCharge(stack, player, 1)) {
                player.setAirSupply(300);
            } else if (player.canEat(false) && RechargeHelper.consumeCharge(stack, player, 1)) {
                player.getFoodData().eat(1, 0.3F);
            }
        }
    }

    @Override
    public int getMaxCharge(ItemStack stack, @Nullable LivingEntity user) {
        return 200;
    }

    @Override
    public EnumChargeDisplay showInHud(ItemStack stack, @Nullable LivingEntity user) {
        return EnumChargeDisplay.NORMAL;
    }

    @Override
    public boolean willAutoSync(ItemStack stack, Player player) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        switch (kind(stack)) {
            case LIFE -> builder.accept(Component.translatable("item.verdant_charm.life.text").withStyle(ChatFormatting.GOLD));
            case SUSTAIN -> builder.accept(Component.translatable("item.verdant_charm.sustain.text").withStyle(ChatFormatting.GOLD));
            default -> {}
        }
    }
}
