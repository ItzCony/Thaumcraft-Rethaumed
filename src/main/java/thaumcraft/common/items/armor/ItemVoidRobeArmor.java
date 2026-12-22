package thaumcraft.common.items.armor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.items.IGoggles;
import thaumcraft.api.items.IRevealer;
import thaumcraft.common.items.tools.VoidGear;

/** Port of 1.12.2 ItemVoidRobeArmor: the robes with void metal, and with goggles in the hood. */
public class ItemVoidRobeArmor extends ItemRobeArmor implements VoidGear, ISpecialArmor, IGoggles, IRevealer {
    private final int defense;
    private final boolean hood;

    public ItemVoidRobeArmor(Properties properties, ArmorType type) {
        super(properties, ThaumcraftMaterials.ARMORMAT_VOIDROBE, type, 5);
        this.defense = ThaumcraftMaterials.ARMORMAT_VOIDROBE.defense().get(type);
        this.hood = type == ArmorType.HELMET;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        VoidGear.mend(stack, level, owner);
        if (slot != null && slot.isArmor()) {
            VoidGear.mend(stack, level, owner); // sic: see ItemVoidArmor
        }
    }

    @Override
    public int getWarp(ItemStack stack, @Nullable Player player) {
        return 3;
    }

    @Override
    public Share getShare(DamageSource source) {
        boolean magic = source.is(Tags.DamageTypes.IS_MAGIC);
        return new Share(magic, this.defense / (magic ? 35.0 : 25.0));
    }

    /** sic: the bar counts its armor points twice. */
    @Override
    public int getArmorDisplay(Player player) {
        return this.defense;
    }

    @Override
    public boolean showNodes(ItemStack stack, LivingEntity user) {
        return this.hood;
    }

    @Override
    public boolean showIngamePopups(ItemStack stack, LivingEntity user) {
        return this.hood;
    }
}
