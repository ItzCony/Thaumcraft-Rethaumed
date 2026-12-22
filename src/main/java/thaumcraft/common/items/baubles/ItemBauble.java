package thaumcraft.common.items.baubles;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.BaubleType;
import thaumcraft.api.baubles.IBauble;
import thaumcraft.api.items.IVisDiscountGear;

/** Port of 1.12.2 ItemBaubles, and of the baubles whose power is in PlayerEvents or in the client. */
public class ItemBauble extends Item implements IBauble, IVisDiscountGear {
    private final BaubleType type;
    private final int visDiscount;

    public ItemBauble(Properties properties, BaubleType type, int visDiscount) {
        super(properties.stacksTo(1));
        this.type = type;
        this.visDiscount = visDiscount;
    }

    public ItemBauble(Properties properties, BaubleType type) {
        this(properties, type, 0);
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return this.type;
    }

    @Override
    public int getVisDiscount(ItemStack stack, @Nullable Player player) {
        return this.visDiscount;
    }
}
