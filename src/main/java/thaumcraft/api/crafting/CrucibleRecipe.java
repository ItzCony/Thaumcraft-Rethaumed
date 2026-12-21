package thaumcraft.api.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModRecipes;

/**
 * Port of 1.12.2 {@code thaumcraft.api.crafting.CrucibleRecipe}: an item (the catalyst) dropped into a heated
 * crucible that holds at least {@link #aspects()} turns into {@link #result()}, using up those aspects.
 * <p>JSON ({@code type: "thaumcraft:crucible"}):
 * <pre>{"research": "METALLURGY@2", "catalyst": "#c:ingots/iron", "aspects": {"praecantatio": 5, "terra": 5},
 *  "result": {"id": "thaumcraft:ingot_thaumium"}}</pre>
 */
public record CrucibleRecipe(String research, String group, Ingredient catalyst, AspectList aspects, ItemStackTemplate result)
        implements Recipe<CrucibleRecipe.Input> {

    public static final MapCodec<CrucibleRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("research", "").forGetter(CrucibleRecipe::research),
            Codec.STRING.optionalFieldOf("group", "").forGetter(CrucibleRecipe::group),
            Ingredient.CODEC.fieldOf("catalyst").forGetter(CrucibleRecipe::catalyst),
            AspectEntry.ASPECT_MAP_CODEC.fieldOf("aspects").forGetter(CrucibleRecipe::aspects),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CrucibleRecipe::result)
    ).apply(i, CrucibleRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrucibleRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CrucibleRecipe::research,
            ByteBufCodecs.STRING_UTF8, CrucibleRecipe::group,
            Ingredient.CONTENTS_STREAM_CODEC, CrucibleRecipe::catalyst,
            AspectList.STREAM_CODEC.cast(), CrucibleRecipe::aspects,
            ItemStackTemplate.STREAM_CODEC, CrucibleRecipe::result,
            CrucibleRecipe::new);

    /** What the crucible offers a recipe: the dropped item (count 1) and the aspects dissolved in the water. */
    public record Input(ItemStack catalyst, AspectList aspects) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? this.catalyst : ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    /** 1.12 matches(AspectList, ItemStack): catalyst fits and every required aspect is present in sufficient amount. */
    @Override
    public boolean matches(Input input, Level level) {
        if (!this.catalyst.test(input.catalyst()) || input.aspects() == null) {
            return false;
        }
        for (Aspect tag : this.aspects.getAspects()) {
            if (input.aspects().getAmount(tag) < this.aspects.getAmount(tag)) {
                return false;
            }
        }
        return true;
    }

    /** 1.12 removeMatching: a copy of the crucible's aspects minus the ones this recipe consumes. */
    public AspectList removeMatching(AspectList itags) {
        AspectList temptags = itags.copy();
        for (Aspect tag : this.aspects.getAspects()) {
            temptags.remove(tag, this.aspects.getAmount(tag));
        }
        return temptags;
    }

    public ItemStack getRecipeOutput() {
        return this.result.create();
    }

    @Override
    public ItemStack assemble(Input input) {
        return this.result.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public RecipeSerializer<CrucibleRecipe> getSerializer() {
        return ModRecipes.CRUCIBLE_SERIALIZER.get();
    }

    @Override
    public RecipeType<CrucibleRecipe> getType() {
        return ModRecipes.CRUCIBLE_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipes.CRUCIBLE_CATEGORY.get();
    }
}
