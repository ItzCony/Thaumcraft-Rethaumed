package thaumcraft.common.items.curios;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 ItemPrimordialPearl: eight uses in recipes, and it shrinks from a pearl to a nodule to a mote. */
public class ItemPrimordialPearl extends Item {
    public static final int USES = 8;

    public ItemPrimordialPearl(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        int damage = instance.getOrDefault(DataComponents.DAMAGE, 0);
        return damage < USES - 1
                ? new ItemStackTemplate(this, DataComponentPatch.builder().set(DataComponents.DAMAGE, damage + 1).build()) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        int damage = stack.getDamageValue();
        return Component.translatable(this.getDescriptionId() + (damage < 3 ? ".pearl" : damage < 6 ? ".nodule" : ".mote"));
    }
}
