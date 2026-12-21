package thaumcraft.api.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModRecipes;

/**
 * Port of 1.12.2 IArcaneRecipe / ShapedArcaneRecipe / ShapelessArcaneRecipe: a crafting recipe that also needs vis
 * from the aura and vis crystals, and only works in the arcane workbench.
 * <p>JSON: a vanilla shaped / shapeless recipe with {@code type: "thaumcraft:arcane_shaped"} or
 * {@code "thaumcraft:arcane_shapeless"} plus {@code "research"}, {@code "vis"} and
 * {@code "crystals": {"ignis": 1}} (primal aspects only, the workbench has no slot for others).
 * <p>{@code "keep_components": true} moves the data of the first ingredient to the result (1.12 ShapedArcaneVoidJar).
 */
public record ArcaneRecipe(String research, int vis, AspectList crystals, boolean keepComponents, CraftingRecipe recipe) implements Recipe<ArcaneRecipe.Input> {

    /** The 3x3 grid and the crystals (aspect -> count) lying in the workbench. */
    public record Input(CraftingInput grid, AspectList crystals) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return this.grid.getItem(index);
        }

        @Override
        public int size() {
            return this.grid.size();
        }
    }

    /** Extends the serializer of a vanilla crafting recipe with the arcane fields. */
    @SuppressWarnings("unchecked")
    public static <R extends CraftingRecipe> RecipeSerializer<ArcaneRecipe> serializer(RecipeSerializer<R> crafting) {
        return new RecipeSerializer<>(
                RecordCodecBuilder.mapCodec(i -> i.group(
                        Codec.STRING.optionalFieldOf("research", "").forGetter(ArcaneRecipe::research),
                        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("vis", 0).forGetter(ArcaneRecipe::vis),
                        AspectEntry.ASPECT_MAP_CODEC.optionalFieldOf("crystals", new AspectList()).forGetter(ArcaneRecipe::crystals),
                Codec.BOOL.optionalFieldOf("keep_components", false).forGetter(ArcaneRecipe::keepComponents),
                        crafting.codec().forGetter(r -> (R) r.recipe())
                ).apply(i, ArcaneRecipe::new)),
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, ArcaneRecipe::research,
                        ByteBufCodecs.VAR_INT, ArcaneRecipe::vis,
                        AspectList.STREAM_CODEC.cast(), ArcaneRecipe::crystals,
                ByteBufCodecs.BOOL, ArcaneRecipe::keepComponents,
                        crafting.streamCodec(), r -> (R) r.recipe(),
                        ArcaneRecipe::new));
    }

    @Override
    public boolean matches(Input input, Level level) {
        for (Aspect aspect : this.crystals.getAspects()) {
            if (input.crystals().getAmount(aspect) < this.crystals.getAmount(aspect)) {
                return false;
            }
        }
        return this.recipe.matches(input.grid(), level);
    }

    @Override
    public ItemStack assemble(Input input) {
        ItemStack result = this.recipe.assemble(input.grid());
        if (this.keepComponents) {
            input.grid().items().stream().filter(stack -> !stack.isEmpty()).findFirst()
                    .ifPresent(stack -> result.applyComponents(stack.getComponentsPatch()));
        }

        return result;
    }

    /** Not in the vanilla recipe book, so the limited crafting game rule cannot lock it: research does that. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return this.recipe.group();
    }

    @Override
    public RecipeSerializer<ArcaneRecipe> getSerializer() {
        return this.recipe instanceof ShapedRecipe ? ModRecipes.ARCANE_SHAPED_SERIALIZER.get() : ModRecipes.ARCANE_SHAPELESS_SERIALIZER.get();
    }

    @Override
    public RecipeType<ArcaneRecipe> getType() {
        return ModRecipes.ARCANE_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipes.ARCANE_CATEGORY.get();
    }
}
