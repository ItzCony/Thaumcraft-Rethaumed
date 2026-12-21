package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.CrucibleRecipe;

/**
 * Thaumcraft recipe types. 1.12 kept its own recipe map in ThaumcraftApi; here every Thaumcraft recipe is a
 * regular datapack recipe ({@code data/<ns>/recipe/...json}) so packs can add, replace or remove them.
 */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Thaumcraft.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Thaumcraft.MODID);
    public static final DeferredRegister<RecipeBookCategory> RECIPE_BOOK_CATEGORIES = DeferredRegister.create(Registries.RECIPE_BOOK_CATEGORY, Thaumcraft.MODID);

    public static final Supplier<RecipeType<CrucibleRecipe>> CRUCIBLE_TYPE = RECIPE_TYPES.register("crucible",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "crucible")));
    public static final Supplier<RecipeSerializer<CrucibleRecipe>> CRUCIBLE_SERIALIZER = RECIPE_SERIALIZERS.register("crucible",
            () -> new RecipeSerializer<>(CrucibleRecipe.MAP_CODEC, CrucibleRecipe.STREAM_CODEC));
    public static final Supplier<RecipeBookCategory> CRUCIBLE_CATEGORY = RECIPE_BOOK_CATEGORIES.register("crucible", RecipeBookCategory::new);

    private ModRecipes() {}
}
