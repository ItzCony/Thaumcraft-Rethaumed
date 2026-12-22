package thaumcraft.common.lib.utils;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/** Port of the parts of 1.12.2 InventoryUtils that are used so far. */
public final class InventoryUtils {
    /** Common tags that hold one material each, like the entries of the ore dictionary did. */
    private static final Set<String> MATERIALS = Set.of("ingots", "nuggets", "gems", "dusts", "ores", "storage_blocks", "plates", "bricks", "chests");
    private static final Set<String> SINGLE_MATERIALS = Set.of("leathers", "feathers", "eggs", "gunpowders");

    /** Puts the stack into whatever takes items on that side, the rest is thrown out there. */
    public static void ejectStackAt(Level level, BlockPos pos, Direction side, ItemStack stack) {
        BlockPos target = pos.relative(side);
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, target, side.getOpposite());
        ItemStack left = handler == null ? stack : ItemUtil.insertItemReturnRemaining(handler, stack, false, null);
        if (left.isEmpty()) {
            return;
        }
        // in front of a wall it drops where it is
        BlockPos out = level.getBlockState(target).isCollisionShapeFullBlock(level, target) ? pos : target;
        level.addFreshEntity(new ItemEntity(level, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, left,
                0.3 * side.getStepX(), 0.3 * side.getStepY(), 0.3 * side.getStepZ()));
    }

    /** Whether the main inventory holds as many of the item as {@code stack} does. */
    public static boolean isPlayerCarryingAmount(Player player, ItemStack stack, boolean ore) {
        int count = stack.getCount();
        for (ItemStack carried : player.getInventory().getNonEquipmentItems()) {
            if (matches(carried, stack, ore)) {
                count -= carried.getCount();
            }
        }
        return !stack.isEmpty() && count <= 0;
    }

    /** Takes {@code stack} from the main inventory, or nothing at all when there is not enough. */
    public static boolean consumePlayerItem(Player player, ItemStack stack, boolean ore) {
        if (!isPlayerCarryingAmount(player, stack, ore)) {
            return false;
        }
        int count = stack.getCount();
        for (ItemStack carried : player.getInventory().getNonEquipmentItems()) {
            if (count > 0 && matches(carried, stack, ore)) {
                int taken = Math.min(count, carried.getCount());
                carried.shrink(taken);
                count -= taken;
            }
        }
        player.getInventory().setChanged();
        return true;
    }

    /** The same item in the same state, with at least the special components of {@code wanted}, or another item of its material. */
    private static boolean matches(ItemStack stack, ItemStack wanted, boolean ore) {
        if (stack.isEmpty()) {
            return false;
        }
        if (ore && wanted.tags().anyMatch(tag -> isMaterial(tag) && stack.is(tag))) {
            return true;
        }
        return stack.is(wanted.getItem()) && stack.getDamageValue() == wanted.getDamageValue()
                && wanted.getComponentsPatch().entrySet().stream()
                        .allMatch(e -> e.getValue().equals(java.util.Optional.ofNullable(stack.get(e.getKey()))));
    }

    private static boolean isMaterial(TagKey<Item> tag) {
        String path = tag.location().getPath();
        int slash = path.indexOf('/');
        return tag.location().getNamespace().equals("c") && (slash < 0 ? SINGLE_MATERIALS.contains(path) : MATERIALS.contains(path.substring(0, slash)));
    }

    private InventoryUtils() {}
}
