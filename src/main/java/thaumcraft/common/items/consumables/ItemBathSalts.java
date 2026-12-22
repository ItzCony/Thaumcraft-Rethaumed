package thaumcraft.common.items.consumables;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of 1.12.2 ItemBathSalts: thrown into water they soon turn it into purifying fluid (see EntityEvents). */
public class ItemBathSalts extends Item {
    public ItemBathSalts(Properties properties) {
        super(properties);
    }

    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return 200;
    }
}
