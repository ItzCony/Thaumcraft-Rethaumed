package thaumcraft.common.lib.crafting;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModRecipes;
import java.util.List;
import thaumcraft.api.aspects.Aspect;

/**
 * Port of 1.12.2 RecipeMagicDust: bowl, flint, redstone and three vis crystals of different aspects, in any order.
 * The bowl and the flint stay in the grid.
 */
public class RecipeMagicDust extends CustomRecipe {
    public static final RecipeMagicDust INSTANCE = new RecipeMagicDust();

    private RecipeMagicDust() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.ingredientCount() != 6) return false;
        Set<Object> found = new HashSet<>();
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            Object part;
            if (stack.is(ModItems.CRYSTAL_ESSENCE.get())) {
                AspectList aspects = stack.get(ModDataComponents.ASPECTS.get());
                if (aspects == null || aspects.size() == 0) return false;
                part = aspects.getAspects()[0];
            } else if (stack.is(Items.BOWL) || stack.is(Items.FLINT) || stack.is(Items.REDSTONE)) {
                part = stack.getItem();
            } else {
                return false;
            }
            if (!found.add(part)) return false;
        }
        // six different parts, so three of them are crystals only when all three items are there
        return found.contains(Items.BOWL) && found.contains(Items.FLINT) && found.contains(Items.REDSTONE);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return new ItemStack(ModItems.SALIS_MUNDUS.get());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < remaining.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(Items.FLINT) || stack.is(Items.BOWL)) {
                remaining.set(i, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<RecipeMagicDust> getSerializer() {
        return ModRecipes.SALIS_MUNDUS_SERIALIZER.get();
    }

    /** For the Thaumonomicon: the crystals stand for any three different ones. */
    public static List<List<ItemStack>> shownIngredients() {
        List<ItemStack> crystals = Aspect.getPrimalAspects().stream().map(a -> ModItems.CRYSTAL_ESSENCE.get().makeStack(a)).toList();
        return List.of(List.of(new ItemStack(Items.FLINT)), List.of(new ItemStack(Items.BOWL)), List.of(new ItemStack(Items.REDSTONE)),
                crystals, crystals, crystals);
    }
}
