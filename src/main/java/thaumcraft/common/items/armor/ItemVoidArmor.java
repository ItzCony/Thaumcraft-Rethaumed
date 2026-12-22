package thaumcraft.common.items.armor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.common.items.tools.VoidGear;

/** Port of 1.12.2 ItemVoidArmor. */
public class ItemVoidArmor extends Item implements VoidGear {
    public ItemVoidArmor(Properties properties, ArmorType type) {
        super(properties.humanoidArmor(ThaumcraftMaterials.ARMORMAT_VOID, type));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        VoidGear.mend(stack, level, owner);
        if (slot != null && slot.isArmor()) {
            VoidGear.mend(stack, level, owner); // sic: worn it did so twice, as an item and as armor
        }
    }
}
