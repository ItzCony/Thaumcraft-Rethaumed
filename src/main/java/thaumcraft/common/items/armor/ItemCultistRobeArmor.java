package thaumcraft.common.items.armor;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.api.items.IWarpingGear;

/** Port of 1.12.2 ItemCultistRobeArmor and ItemCultistBoots: they save a little vis and warp who wears them. */
public class ItemCultistRobeArmor extends Item implements IWarpingGear, IVisDiscountGear {
    public ItemCultistRobeArmor(Properties properties, ArmorMaterial material, ArmorType type) {
        super(properties.humanoidArmor(material, type));
    }

    @Override
    public int getWarp(ItemStack stack, @Nullable Player player) {
        return 1;
    }

    @Override
    public int getVisDiscount(ItemStack stack, @Nullable Player player) {
        return 1;
    }
}
