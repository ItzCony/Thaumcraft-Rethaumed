package thaumcraft.common.items.armor;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.common.Tags;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.items.IGoggles;
import thaumcraft.api.items.IRevealer;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ItemFortressArmor. An infusion can put goggles and one of three masks on the helmet. */
public class ItemFortressArmor extends Item implements ISpecialArmor, IGoggles, IRevealer {
    /** Makes warp events milder. */
    public static final int GRINNING_DEVIL = 0;
    /** Withers who hits its wearer. */
    public static final int ANGRY_GHOST = 1;
    /** Heals its wearer with the blood of others. */
    public static final int SIPPING_FIEND = 2;

    private final int defense;

    public ItemFortressArmor(Properties properties, ArmorType type) {
        super(properties.humanoidArmor(ThaumcraftMaterials.ARMORMAT_FORTRESS, type));
        this.defense = ThaumcraftMaterials.ARMORMAT_FORTRESS.defense().get(type);
    }

    /** Whether that mask is on the helmet that is worn. */
    public static boolean wearsMask(LivingEntity wearer, int mask) {
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        return helmet.getItem() instanceof ItemFortressArmor && helmet.getOrDefault(ModDataComponents.MASK.get(), -1) == mask;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        if (stack.has(ModDataComponents.GOGGLES.get())) {
            builder.accept(Component.translatable("item.thaumcraft.goggles").withStyle(ChatFormatting.DARK_PURPLE));
        }
        Integer mask = stack.get(ModDataComponents.MASK.get());
        if (mask != null) {
            builder.accept(Component.translatable("item.fortress_helm.mask." + mask).withStyle(ChatFormatting.GOLD));
        }
        super.appendHoverText(stack, context, display, builder, flag);
    }

    @Override
    public Share getShare(DamageSource source) {
        if (source.is(Tags.DamageTypes.IS_MAGIC)) {
            return new Share(true, this.defense / 35.0);
        }
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return new Share(true, this.defense / 20.0);
        }
        return new Share(false, this.defense / 25.0);
    }

    /** sic: one for each piece no matter how many are worn, and one more with a mask. */
    @Override
    public int getExtraArmor(Player player) {
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        return helmet.getItem() instanceof ItemFortressArmor && helmet.has(ModDataComponents.MASK.get()) ? 2 : 1;
    }

    @Override
    public int getExtraToughness(Player player) {
        return 1;
    }

    @Override
    public int getArmorDisplay(Player player) {
        return this.getExtraArmor(player);
    }

    @Override
    public boolean showNodes(ItemStack stack, LivingEntity user) {
        return stack.has(ModDataComponents.GOGGLES.get());
    }

    @Override
    public boolean showIngamePopups(ItemStack stack, LivingEntity user) {
        return stack.has(ModDataComponents.GOGGLES.get());
    }
}
