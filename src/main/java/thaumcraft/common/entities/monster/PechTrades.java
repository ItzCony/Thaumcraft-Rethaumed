package thaumcraft.common.entities.monster;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/**
 * Port of the trades of the pechs from 1.12.2 ConfigEntities.
 */
public final class PechTrades {
    /** @param value from 1 to 5 */
    public record Trade(int value, ItemStack result) {}

    /** @param pechType 0 is a forager, 1 a mage and 2 a stalker */
    public static List<Trade> of(int pechType, RegistryAccess registries) {
        List<Trade> trades = new ArrayList<>();
        switch (pechType) {
            case 1 -> {
                for (Aspect aspect : List.of(Aspect.AIR, Aspect.EARTH, Aspect.FIRE, Aspect.WATER, Aspect.ORDER, Aspect.ENTROPY)) {
                    add(trades, 1, crystal(aspect));
                }
                // sic: they should have been regeneration and healing, but by the numbers of before 1.9, which say nothing since
                add(trades, 2, Items.POTION, Items.POTION);
                add(trades, 2, crystal(Aspect.FLUX));
                add(trades, 3, Items.EXPERIENCE_BOTTLE, Items.EXPERIENCE_BOTTLE);
                add(trades, 3, crystal(Aspect.AURA));
                add(trades, 3, Items.GOLDEN_APPLE);
                add(trades, 4, ModItems.CLOTH_BOOTS, ModItems.CLOTH_CHEST, ModItems.CLOTH_LEGS);
                add(trades, 5, Items.ENCHANTED_GOLDEN_APPLE, ModItems.PECH_WAND, ModItems.CURIO_KNOWLEDGE, ModItems.AMULET_VIS_FOUND);
            }
            case 2 -> {
                for (DyeColor dye : DyeColor.values()) {
                    if (dye != DyeColor.WHITE) { // sic
                        add(trades, 1, ModBlocks.CANDLES.get(dye));
                    }
                }
                add(trades, 2, Items.GHAST_TEAR);
                add(trades, 2, book(registries, Enchantments.POWER));
                add(trades, 3, Items.EXPERIENCE_BOTTLE, Items.EXPERIENCE_BOTTLE, Items.GOLDEN_APPLE);
                add(trades, 4, Items.ENCHANTED_GOLDEN_APPLE);
                trades.add(new Trade(4, ItemStack.EMPTY)); // sic: the eldritch eye, which 1.12 never registered
                add(trades, 5, ModItems.RING_APPRENTICE);
                add(trades, 5, book(registries, Enchantments.FLAME));
                add(trades, 5, book(registries, Enchantments.INFINITY));
                add(trades, 5, ModItems.CURIO_KNOWLEDGE);
            }
            default -> {
                add(trades, 1, ModItems.CLUSTER_IRON, ModItems.CLUSTER_GOLD, ModItems.CLUSTER_CINNABAR, ModItems.CLUSTER_QUARTZ);
                metal(trades, "copper", ModItems.CLUSTER_COPPER);
                metal(trades, "tin", ModItems.CLUSTER_TIN);
                metal(trades, "silver", ModItems.CLUSTER_SILVER);
                metal(trades, "lead", ModItems.CLUSTER_LEAD);
                add(trades, 2, Items.BLAZE_ROD, ModBlocks.SAPLING_GREATWOOD, Items.DRAGON_BREATH);
                add(trades, 3, Items.EXPERIENCE_BOTTLE, Items.EXPERIENCE_BOTTLE, Items.GOLDEN_APPLE);
                add(trades, 4, ModItems.THAUMIUM_PICK, ModItems.THAUMIUM_AXE, ModItems.THAUMIUM_HOE);
                add(trades, 5, Items.ENCHANTED_GOLDEN_APPLE, ModBlocks.SAPLING_SILVERWOOD, ModItems.CURIO_KNOWLEDGE);
                // sic: these three were meant for the others
                add(trades, 5, Items.TOTEM_OF_UNDYING);
                add(trades, 2, Items.COMPASS);
                add(trades, 4, Items.SPECTRAL_ARROW);
            }
        }
        return trades;
    }

    private static void add(List<Trade> trades, int value, ItemLike... items) {
        for (ItemLike item : items) {
            add(trades, value, new ItemStack(item));
        }
    }

    private static void add(List<Trade> trades, int value, ItemStack stack) {
        trades.add(new Trade(value, stack));
    }

    /** Only when some mod has the metal. */
    private static void metal(List<Trade> trades, String metal, ItemLike cluster) {
        if (BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + metal))).iterator().hasNext()) {
            add(trades, 1, cluster);
        }
    }

    private static ItemStack crystal(Aspect aspect) {
        return ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect);
    }

    private static ItemStack book(RegistryAccess registries, ResourceKey<Enchantment> enchantment) {
        return EnchantmentHelper.createBook(new EnchantmentInstance(registries.getOrThrow(enchantment), 1));
    }

    private PechTrades() {}
}
