package thaumcraft.common.lib.utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.mixin.ItemStackTheFlatteningFixAccessor;

/** Port of the parts of 1.12.2 InventoryUtils that are used so far. */
public final class InventoryUtils {
    /** Common tags that hold one material each, like the entries of the ore dictionary did. */
    private static final Set<String> MATERIALS = Set.of("ingots", "nuggets", "gems", "dusts", "ores", "storage_blocks", "plates", "bricks", "chests");
    private static final Set<String> SINGLE_MATERIALS = Set.of("leathers", "feathers", "eggs", "gunpowders", "strings", "bones", "slime_balls", "ender_pearls",
            "nether_stars", "music_discs", "dyes", "gravels", "sands", "netherracks", "obsidians", "end_stones", "glass_blocks", "glass_panes");
    private static final Set<TagKey<Item>> VANILLA_MATERIALS = Set.of(ItemTags.LOGS, ItemTags.PLANKS, ItemTags.WOODEN_SLABS, ItemTags.WOODEN_STAIRS,
            ItemTags.LEAVES, ItemTags.SAPLINGS, ItemTags.WOODEN_FENCES, ItemTags.FENCE_GATES);

    /**
     * 1.12 ThaumcraftInvHelper.InvFilter: when two stacks count as the same.
     *
     * @param igDmg any damage, and any variant of what was one item with many damage values in 1.12
     * @param igNBT any other components
     * @param useOre also another item of the same material
     * @param useMod anything of the same mod
     */
    public record InvFilter(boolean igDmg, boolean igNBT, boolean useOre, boolean useMod) {
        public static final InvFilter STRICT = new InvFilter(false, false, false, false);
        public static final InvFilter BASE_ORE = new InvFilter(false, false, true, false);
    }

    /** @param size what the filter says how many of it, 0 for any number */
    public record Match(ItemStack stack, int size) {
        private static final Match NONE = new Match(ItemStack.EMPTY, 0);
    }

    public static @Nullable ResourceHandler<ItemResource> getItemHandlerAt(Level level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.Item.BLOCK, pos, side);
    }

    public static boolean areItemStacksEqual(ItemStack first, ItemStack second, InvFilter filter) {
        if (first.isEmpty() || second.isEmpty()) {
            return first.isEmpty() && second.isEmpty();
        }
        if (filter.useMod) {
            return id(first).getNamespace().equals(id(second).getNamespace());
        }
        if (filter.useOre && first.tags().anyMatch(tag -> isMaterial(tag) && second.is(tag))) {
            return true;
        }
        if (!first.is(second.getItem()) && !(filter.igDmg && isVariant(first.getItem(), second.getItem()))) {
            return false;
        }
        return (filter.igDmg || first.getDamageValue() == second.getDamageValue()) && (filter.igNBT || withoutDamage(first).equals(withoutDamage(second)));
    }

    private static DataComponentPatch withoutDamage(ItemStack stack) {
        return stack.getComponentsPatch().forget(type -> type == DataComponents.DAMAGE);
    }

    private static Identifier id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Whether both were one item in 1.12, told apart by their damage: the colours of wool, the kinds of planks, nuggets of Thaumcraft... */
    public static boolean isVariant(Item first, Item second) {
        return first == second || Variants.family(first).equals(Variants.family(second));
    }

    private static final class Variants {
        private static final List<String> THAUMCRAFT = List.of("nugget_", "cluster_", "ingot_", "plate_", "chunk_", "mind_", "module_", "seal_", "curio_",
                "celestial_notes_", "loot_bag_");
        /** From the id of today to the one before 1.13; vanilla keeps that list to update worlds. */
        private static final Map<String, String> VANILLA = new HashMap<>();

        static {
            ItemStackTheFlatteningFixAccessor.getMap().forEach((old, now) -> VANILLA.put(now, old.substring(0, old.lastIndexOf('.'))));
        }

        private static String family(Item item) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Thaumcraft.MODID)) {
                return THAUMCRAFT.stream().filter(id.getPath()::startsWith).findFirst().orElse(id.getPath());
            }
            return VANILLA.getOrDefault(id.toString(), id.toString());
        }
    }

    /** Whether the filter lets the stack through; one without any entries lets all through as a blacklist and nothing as a whitelist. */
    public static boolean matchesFilters(List<ItemStack> filterStacks, boolean blacklist, ItemStack stack, InvFilter filter) {
        return !findFirstMatch(filterStacks, new int[filterStacks.size()], blacklist, List.of(stack), filter).stack.isEmpty();
    }

    /** The first of the stacks that the filter lets through, and how many of it the entry says; empty when there is none. */
    public static Match findFirstMatch(List<ItemStack> filterStacks, int[] sizes, boolean blacklist, List<ItemStack> stacks, InvFilter filter) {
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            int entry = -1;
            for (int i = 0; i < filterStacks.size() && entry < 0; i++) {
                if (!filterStacks.get(i).isEmpty() && areItemStacksEqual(filterStacks.get(i), stack, filter)) {
                    entry = i;
                }
            }
            if (blacklist != entry >= 0) {
                return new Match(stack, blacklist ? 0 : sizes[entry]);
            }
        }
        return Match.NONE;
    }

    /** @param leaveOne only what there are two of at least */
    public static ItemStack findFirstMatch(List<ItemStack> filterStacks, boolean blacklist, ResourceHandler<ItemResource> inventory, InvFilter filter, boolean leaveOne) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = ItemUtil.getStack(inventory, slot);
            if (matchesFilters(filterStacks, blacklist, stack, filter) && (!leaveOne || countTotalItemsIn(inventory, stack, filter) >= 2)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static int countTotalItemsIn(@Nullable ResourceHandler<ItemResource> inventory, ItemStack stack, InvFilter filter) {
        int count = 0;
        for (int slot = 0; inventory != null && slot < inventory.size(); slot++) {
            ItemStack inside = ItemUtil.getStack(inventory, slot);
            if (areItemStacksEqual(stack, inside, filter)) {
                count += inside.getCount();
            }
        }
        return count;
    }

    /** Of the items that lie around the middle of the block. */
    public static int countStackInWorld(Level level, BlockPos pos, ItemStack stack, double range, InvFilter filter) {
        return level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(pos.getCenter(), range * 2.0, range * 2.0, range * 2.0)).stream()
                .filter(item -> areItemStacksEqual(stack, item.getItem(), filter)).mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** Takes as many as {@code stack} has, or what there is. Only items of one kind come out, those of {@code stack} as far as the filter allows others. */
    public static ItemStack removeStackFrom(ResourceHandler<ItemResource> inventory, ItemStack stack, InvFilter filter) {
        ItemStack taken = ItemStack.EMPTY;
        try (Transaction transaction = Transaction.openRoot()) {
            for (int slot = 0; slot < inventory.size() && taken.getCount() < stack.getCount(); slot++) {
                ItemStack inside = ItemUtil.getStack(inventory, slot);
                if (!areItemStacksEqual(stack, inside, filter) || !taken.isEmpty() && !ItemStack.isSameItemSameComponents(taken, inside)) {
                    continue;
                }
                int amount = inventory.extract(slot, ItemResource.of(inside), stack.getCount() - taken.getCount(), transaction);
                if (amount > 0) {
                    taken = inside.copyWithCount(taken.getCount() + amount);
                }
            }
            transaction.commit();
        }
        return taken;
    }

    public static void dropItemAtEntity(Level level, ItemStack stack, Entity entity) {
        if (!stack.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY() + entity.getEyeHeight() / 2.0F, entity.getZ(), stack.copy()));
        }
    }

    /** Puts the stack into whatever takes items on that side, the rest is thrown out there. */
    public static void ejectStackAt(Level level, BlockPos pos, Direction side, ItemStack stack) {
        BlockPos target = pos.relative(side);
        ResourceHandler<ItemResource> handler = getItemHandlerAt(level, target, side.getOpposite());
        ItemStack left = handler == null ? stack : ItemUtil.insertItemReturnRemaining(handler, stack, false, null);
        if (left.isEmpty()) {
            return;
        }
        // in front of a wall it drops where it is
        BlockPos out = level.getBlockState(target).isCollisionShapeFullBlock(level, target) ? pos : target;
        level.addFreshEntity(new ItemEntity(level, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, left,
                0.3 * side.getStepX(), 0.3 * side.getStepY(), 0.3 * side.getStepZ()));
    }

    /** Takes the stacks from the blocks on all sides but the upper one, or else from the player; all of them or nothing. */
    public static boolean consumeItemsFromAdjacentInventoryOrPlayer(Level level, BlockPos pos, Player player, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (!checkAdjacentChests(level, pos, stack) && !isPlayerCarryingAmount(player, stack, true)) {
                return false;
            }
        }
        for (ItemStack stack : stacks) {
            // in 1.12 the part that the chests had was gone as well
            if (!checkAdjacentChests(level, pos, stack) || !consumeFromAdjacentChests(level, pos, stack.copy())) {
                consumePlayerItem(player, stack, true);
            }
        }
        return true;
    }

    public static boolean checkAdjacentChests(Level level, BlockPos pos, ItemStack stack) {
        int missing = stack.getCount();
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                missing -= countTotalItemsIn(getItemHandlerAt(level, pos.relative(side), side.getOpposite()), stack, InvFilter.BASE_ORE);
            }
        }
        return missing <= 0;
    }

    /** @param stack shrinks by what was found */
    private static boolean consumeFromAdjacentChests(Level level, BlockPos pos, ItemStack stack) {
        for (Direction side : Direction.values()) {
            ResourceHandler<ItemResource> inventory = side == Direction.UP ? null : getItemHandlerAt(level, pos.relative(side), side.getOpposite());
            if (inventory != null && !stack.isEmpty()) {
                stack.shrink(removeStackFrom(inventory, stack, InvFilter.BASE_ORE).getCount());
            }
        }
        return stack.isEmpty();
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
    public static boolean matches(ItemStack stack, ItemStack wanted, boolean ore) {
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
        return VANILLA_MATERIALS.contains(tag) || tag.location().getNamespace().equals("c") && (slash < 0 ? SINGLE_MATERIALS.contains(path) : MATERIALS.contains(path.substring(0, slash)));
    }

    private InventoryUtils() {}
}
