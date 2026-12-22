package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;

/** Port of 1.12.2 ItemVoidShovel. */
public class ItemVoidShovel extends ShovelItem implements VoidGear {
    public ItemVoidShovel(Properties properties) {
        super(ThaumcraftMaterials.TOOLMAT_VOID, 1.5F, -3.0F, properties);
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
