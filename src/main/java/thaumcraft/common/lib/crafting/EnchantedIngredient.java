package thaumcraft.common.lib.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModRecipes;

/** Port of 1.12.2 InventoryUtils.checkEnchantedPlaceholder: any item, or book, with at least this enchantment. */
public record EnchantedIngredient(Holder<Enchantment> enchantment, int level) implements ICustomIngredient {
    public static final MapCodec<EnchantedIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Enchantment.CODEC.fieldOf("enchantment").forGetter(EnchantedIngredient::enchantment),
            Codec.INT.optionalFieldOf("level", 1).forGetter(EnchantedIngredient::level)
    ).apply(i, EnchantedIngredient::new));

    @Override
    public boolean test(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(this.enchantment) >= this.level;
    }

    @Override
    public Stream<Holder<Item>> items() {
        return Stream.of(ModItems.ENCHANTED_PLACEHOLDER);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return ModRecipes.ENCHANTED_INGREDIENT.get();
    }

    @Override
    public SlotDisplay display() {
        ItemStack shown = new ItemStack(ModItems.ENCHANTED_PLACEHOLDER.get());
        shown.enchant(this.enchantment, this.level);
        return new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(shown));
    }
}
