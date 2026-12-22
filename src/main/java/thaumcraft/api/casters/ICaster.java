package thaumcraft.api.casters;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 ICaster: an item that casts the focus it holds. */
public interface ICaster {
    /** What the vis costs are multiplied by. */
    float getConsumptionModifier(ItemStack stack, @Nullable Player player, boolean crafting);

    /** @return false when the aura does not have that much; then nothing is taken */
    boolean consumeVis(ItemStack stack, Player player, float amount, boolean crafting, boolean simulate);

    /** Null when it holds none. */
    @Nullable Item getFocus(ItemStack stack);

    ItemStack getFocusStack(ItemStack stack);

    void setFocus(ItemStack stack, ItemStack focus);

    /** The block that an {@link IFocusBlockPicker} works with, empty when there is none. */
    ItemStack getPickedBlock(ItemStack stack);
}
