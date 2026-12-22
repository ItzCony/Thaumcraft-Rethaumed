package thaumcraft.common.items.armor;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorType;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.api.baubles.IBauble;
import thaumcraft.api.items.IGoggles;
import thaumcraft.api.items.IRevealer;
import thaumcraft.api.items.IVisDiscountGear;

/** Port of 1.12.2 ItemGoggles. They are a bauble for the head as well. */
public class ItemGoggles extends Item implements IVisDiscountGear, IRevealer, IGoggles, IBauble {
    public ItemGoggles(Properties properties) {
        super(properties.humanoidArmor(ThaumcraftMaterials.special("goggles", ThaumcraftMaterials.INGOT_BRASS), ArmorType.HELMET)
                .durability(350).rarity(Rarity.RARE));
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return BaubleType.HEAD;
    }

    @Override
    public int getVisDiscount(ItemStack stack, @Nullable Player player) {
        return 5;
    }

    @Override
    public boolean showNodes(ItemStack stack, LivingEntity user) {
        return true;
    }

    @Override
    public boolean showIngamePopups(ItemStack stack, LivingEntity user) {
        return true;
    }
}
