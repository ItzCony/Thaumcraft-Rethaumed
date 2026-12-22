package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;

/** Port of 1.12.2 ItemVoidPickaxe. */
public class ItemVoidPickaxe extends Item implements VoidGear {
    public ItemVoidPickaxe(Properties properties) {
        super(properties.pickaxe(ThaumcraftMaterials.TOOLMAT_VOID, 1.0F, -2.8F));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        VoidGear.mend(stack, level, owner);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        VoidGear.sap(player, entity, 80);
        return false;
    }
}
