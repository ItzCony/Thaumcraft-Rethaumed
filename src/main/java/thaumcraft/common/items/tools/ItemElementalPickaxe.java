package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.ThaumcraftMaterials;

/** Port of 1.12.2 ItemElementalPickaxe: sets fire to who it hits. */
public class ItemElementalPickaxe extends Item {
    public ItemElementalPickaxe(Properties properties) {
        super(properties.pickaxe(ThaumcraftMaterials.TOOLMAT_ELEMENTAL, 1.0F, -2.8F));
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel level && (!(entity instanceof Player) || level.isPvpAllowed())) {
            entity.igniteForSeconds(2.0F);
        }
        return false;
    }
}
