package thaumcraft.common.items.tools;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;

/** Port of 1.12.2 ItemCrimsonBlade: the sword of a Crimson Praetor weakens and starves. */
public class ItemCrimsonBlade extends Item implements VoidGear {
    public ItemCrimsonBlade(Properties properties) {
        super(properties.sword(ThaumcraftMaterials.TOOLMAT_CRIMSON_VOID, 3.0F, -2.4F));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        VoidGear.mend(stack, level, owner);
    }

    /** Unlike void metal it does not care for PvP when a monster holds it. */
    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level
                && (!(target instanceof Player) || !(attacker instanceof Player) || level.isPvpAllowed())) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60));
            target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120));
        }
        super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public int getWarp(ItemStack stack, @Nullable Player player) {
        return 2;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("enchantment.special.sapgreat").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, display, builder, flag);
    }
}
