package thaumcraft.common.lib.crafting;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModRecipes;

/** Port of 1.12.2 RecipeTripleMeatTreat: sugar and three nuggets of different meat, in any order. */
public class RecipeTripleMeatTreat extends CustomRecipe {
    public static final RecipeTripleMeatTreat INSTANCE = new RecipeTripleMeatTreat();

    private RecipeTripleMeatTreat() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        Set<Item> found = new HashSet<>();
        for (ItemStack stack : input.items()) {
            if (!stack.isEmpty() && !((stack.is(Items.SUGAR) || stack.is(ModItems.NUGGET_MEAT)) && found.add(stack.getItem()))) {
                return false;
            }
        }
        return found.size() == 4 && found.contains(Items.SUGAR);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return new ItemStack(ModItems.TRIPLE_MEAT_TREAT.get());
    }

    @Override
    public RecipeSerializer<RecipeTripleMeatTreat> getSerializer() {
        return ModRecipes.TRIPLE_MEAT_TREAT_SERIALIZER.get();
    }

    /** For the Thaumonomicon: any nugget in each place, as 1.12 showed it. */
    public static List<List<ItemStack>> shownIngredients() {
        List<ItemStack> meat = BuiltInRegistries.ITEM.getOrThrow(ModItems.NUGGET_MEAT).stream().map(ItemStack::new).toList();
        return List.of(meat, meat, meat, List.of(new ItemStack(Items.SUGAR)));
    }
}
