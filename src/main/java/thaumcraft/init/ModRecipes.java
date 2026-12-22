package thaumcraft.init;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionEnchantmentRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.crafting.InfusionRunicAugmentRecipe;
import thaumcraft.api.crafting.InfusionUpgradeRecipe;
import thaumcraft.common.lib.crafting.EnchantedIngredient;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.common.lib.crafting.RecipeTripleMeatTreat;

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

    public static final Supplier<RecipeType<ArcaneRecipe>> ARCANE_TYPE = RECIPE_TYPES.register("arcane",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "arcane")));
    public static final Supplier<RecipeSerializer<ArcaneRecipe>> ARCANE_SHAPED_SERIALIZER = RECIPE_SERIALIZERS.register("arcane_shaped",
            () -> ArcaneRecipe.serializer(ShapedRecipe.SERIALIZER));
    public static final Supplier<RecipeSerializer<ArcaneRecipe>> ARCANE_SHAPELESS_SERIALIZER = RECIPE_SERIALIZERS.register("arcane_shapeless",
            () -> ArcaneRecipe.serializer(ShapelessRecipe.SERIALIZER));
    public static final Supplier<RecipeBookCategory> ARCANE_CATEGORY = RECIPE_BOOK_CATEGORIES.register("arcane", RecipeBookCategory::new);

    public static final Supplier<RecipeSerializer<RecipeMagicDust>> SALIS_MUNDUS_SERIALIZER = RECIPE_SERIALIZERS.register("salis_mundus",
            () -> new RecipeSerializer<>(MapCodec.unit(RecipeMagicDust.INSTANCE), StreamCodec.unit(RecipeMagicDust.INSTANCE)));

    public static final Supplier<RecipeType<InfusionRecipe>> INFUSION_TYPE = RECIPE_TYPES.register("infusion",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "infusion")));
    public static final Supplier<RecipeSerializer<RecipeTripleMeatTreat>> TRIPLE_MEAT_TREAT_SERIALIZER = RECIPE_SERIALIZERS.register(
            "triple_meat_treat",
            () -> new RecipeSerializer<>(MapCodec.unit(RecipeTripleMeatTreat.INSTANCE), StreamCodec.unit(RecipeTripleMeatTreat.INSTANCE)));
    public static final Supplier<RecipeSerializer<InfusionRecipe>> INFUSION_SERIALIZER = RECIPE_SERIALIZERS.register("infusion",
            () -> new RecipeSerializer<>(InfusionRecipe.MAP_CODEC, InfusionRecipe.STREAM_CODEC));
    public static final Supplier<RecipeBookCategory> INFUSION_CATEGORY = RECIPE_BOOK_CATEGORIES.register("infusion", RecipeBookCategory::new);

    public static final Supplier<RecipeSerializer<InfusionEnchantmentRecipe>> INFUSION_ENCHANTMENT_SERIALIZER = RECIPE_SERIALIZERS.register("infusion_enchantment",
            () -> new RecipeSerializer<>(InfusionEnchantmentRecipe.MAP_CODEC, InfusionEnchantmentRecipe.STREAM_CODEC));

    public static final Supplier<RecipeSerializer<InfusionRunicAugmentRecipe>> INFUSION_RUNIC_SERIALIZER = RECIPE_SERIALIZERS.register("infusion_runic",
            () -> new RecipeSerializer<>(InfusionRunicAugmentRecipe.MAP_CODEC, InfusionRunicAugmentRecipe.STREAM_CODEC));

    public static final Supplier<RecipeSerializer<InfusionUpgradeRecipe>> INFUSION_UPGRADE_SERIALIZER = RECIPE_SERIALIZERS.register("infusion_upgrade",
            () -> new RecipeSerializer<>(InfusionUpgradeRecipe.MAP_CODEC, InfusionUpgradeRecipe.STREAM_CODEC));

    public static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES = DeferredRegister.create(NeoForgeRegistries.INGREDIENT_TYPES, Thaumcraft.MODID);

    public static final Supplier<IngredientType<EnchantedIngredient>> ENCHANTED_INGREDIENT = INGREDIENT_TYPES.register("enchanted",
            () -> new IngredientType<>(EnchantedIngredient.CODEC));

    private ModRecipes() {}
}
