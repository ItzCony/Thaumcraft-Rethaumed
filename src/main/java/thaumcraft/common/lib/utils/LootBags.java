package thaumcraft.common.lib.utils;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 ModConfig.postInitLoot and Utils.generateLoot: what is in loot bags, urns and crates. */
public final class LootBags {
    /** By rarity: common, uncommon, rare. */
    private static final List<WeightedList<Supplier<ItemStack>>> LOOT = build();

    private static List<WeightedList<Supplier<ItemStack>>> build() {
        List<WeightedList.Builder<Supplier<ItemStack>>> bags = List.of(WeightedList.builder(), WeightedList.builder(), WeightedList.builder());
        add(bags, () -> new ItemStack(Items.GOLD_NUGGET), 2500, 0, 0);
        add(bags, () -> new ItemStack(Items.GOLD_NUGGET, 2), 0, 2250, 0);
        add(bags, () -> new ItemStack(Items.GOLD_NUGGET, 3), 0, 0, 2000);
        add(bags, () -> new ItemStack(ModItems.SALIS_MUNDUS.get()), 3, 6, 9);
        add(bags, () -> new ItemStack(Items.CHORUS_FRUIT), 5, 5, 5);
        add(bags, () -> new ItemStack(Items.COMPASS), 5, 5, 5);
        add(bags, () -> new ItemStack(Items.COOKIE), 5, 5, 5);
        add(bags, () -> pearl(7), 1, 3, 0);
        add(bags, () -> pearl(6), 0, 1, 0);
        add(bags, () -> pearl(5), 0, 0, 9);
        add(bags, () -> pearl(3), 0, 0, 3);
        add(bags, () -> pearl(0), 0, 0, 1);
        add(bags, () -> new ItemStack(Items.NETHER_STAR), 0, 0, 1);
        add(bags, () -> new ItemStack(Items.DIAMOND), 10, 50, 50);
        add(bags, () -> new ItemStack(Items.EMERALD), 15, 75, 75);
        add(bags, () -> new ItemStack(Items.GOLD_INGOT), 100, 100, 100);
        add(bags, () -> new ItemStack(Items.ENDER_PEARL), 100, 100, 100);
        add(bags, () -> new ItemStack(ModItems.AMULET_VIS_FOUND.get()), 0, 6, 6);
        add(bags, () -> new ItemStack(ModItems.AMULET_MUNDANE.get()), 10, 0, 0);
        add(bags, () -> new ItemStack(ModItems.RING_MUNDANE.get()), 10, 0, 0);
        add(bags, () -> new ItemStack(ModItems.GIRDLE_MUNDANE.get()), 10, 0, 0);
        add(bags, () -> new ItemStack(ModItems.RING_APPRENTICE.get()), 0, 0, 5);
        add(bags, () -> new ItemStack(ModItems.AMULET_FANCY.get()), 0, 5, 0);
        add(bags, () -> new ItemStack(ModItems.RING_FANCY.get()), 0, 5, 0);
        add(bags, () -> new ItemStack(ModItems.GIRDLE_FANCY.get()), 0, 5, 0);
        add(bags, () -> new ItemStack(Items.EXPERIENCE_BOTTLE), 5, 10, 20);
        add(bags, () -> new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), 1, 2, 3);
        add(bags, () -> new ItemStack(Items.GOLDEN_APPLE), 3, 6, 9);
        add(bags, () -> new ItemStack(Items.BOOK), 10, 10, 10);
        BuiltInRegistries.POTION.listElements().forEach(potion -> {
            add(bags, () -> PotionContents.createItemStack(Items.POTION, potion), 2, 2, 2);
            add(bags, () -> PotionContents.createItemStack(Items.SPLASH_POTION, potion), 2, 2, 2);
            add(bags, () -> PotionContents.createItemStack(Items.LINGERING_POTION, potion), 0, 2, 2);
        });
        return bags.stream().map(WeightedList.Builder::build).toList();
    }

    private static void add(List<WeightedList.Builder<Supplier<ItemStack>>> bags, Supplier<ItemStack> stack, int... weights) {
        for (int rarity = 0; rarity < weights.length; rarity++) {
            if (weights[rarity] > 0) {
                bags.get(rarity).add(stack, weights[rarity]);
            }
        }
    }

    private static ItemStack pearl(int damage) {
        ItemStack stack = new ItemStack(ModItems.PRIMORDIAL_PEARL.get());
        stack.setDamageValue(damage);
        return stack;
    }

    /** @param rarity 0 common, 1 uncommon, 2 rare */
    public static ItemStack generate(int rarity, RandomSource rand, RegistryAccess registries) {
        while (rarity > 0 && rand.nextFloat() < 0.025F * rarity) {
            ItemStack gear = gear(rarity, rand, registries);
            if (!gear.isEmpty()) {
                return gear;
            }
        }
        ItemStack loot = LOOT.get(rarity).getRandomOrThrow(rand).get();
        return loot.is(Items.BOOK) ? enchant(loot, rarity, rand, registries) : loot; // 1.12 threw the enchanted book away
    }

    /** A worn tool or a piece of armour, maybe enchanted. */
    private static ItemStack gear(int rarity, RandomSource rand, RegistryAccess registries) {
        int quality = rand.nextInt(2);
        for (float chance : new float[] {0.2F, 0.15F, 0.1F, 0.095F, 0.095F}) {
            if (rand.nextFloat() < chance) {
                quality++;
            }
        }
        Item item = gearForSlot(rand.nextInt(5), quality);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(rand.nextInt(1 + stack.getMaxDamage() / 6));
        if (rand.nextInt(4) < rarity) {
            stack = enchant(stack, rarity, rand, registries);
        }
        return stack;
    }

    private static ItemStack enchant(ItemStack stack, int rarity, RandomSource rand, RegistryAccess registries) {
        return EnchantmentHelper.enchantItem(rand, stack, (int) (5.0F + rarity * 0.75F * rand.nextInt(18)), registries,
                registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE));
    }

    /** Only the weapon slot is not one kind of thing of better and better material. */
    private static @Nullable Item gearForSlot(int slot, int quality) {
        Item[] gear = switch (slot) {
            case 4 -> new Item[] {Items.LEATHER_HELMET, Items.GOLDEN_HELMET, Items.CHAINMAIL_HELMET, Items.IRON_HELMET, ModItems.THAUMIUM_HELM.get(), Items.DIAMOND_HELMET, ModItems.VOID_HELM.get()};
            case 3 -> new Item[] {Items.LEATHER_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, ModItems.THAUMIUM_CHEST.get(), Items.DIAMOND_CHESTPLATE, ModItems.VOID_CHEST.get()};
            case 2 -> new Item[] {Items.LEATHER_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS, ModItems.THAUMIUM_LEGS.get(), Items.DIAMOND_LEGGINGS, ModItems.VOID_LEGS.get()};
            case 1 -> new Item[] {Items.LEATHER_BOOTS, Items.GOLDEN_BOOTS, Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS, ModItems.THAUMIUM_BOOTS.get(), Items.DIAMOND_BOOTS, ModItems.VOID_BOOTS.get()};
            default -> new Item[] {Items.IRON_AXE, Items.IRON_SWORD, Items.GOLDEN_AXE, Items.GOLDEN_SWORD, ModItems.THAUMIUM_SWORD.get(), Items.DIAMOND_SWORD, ModItems.VOID_SWORD.get()};
        };
        return quality < gear.length ? gear[quality] : null;
    }

    private LootBags() {}
}
