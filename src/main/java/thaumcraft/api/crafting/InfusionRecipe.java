package thaumcraft.api.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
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
import net.neoforged.neoforge.common.util.RecipeMatcher;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModRecipes;

/**
 * Port of 1.12.2 {@code thaumcraft.api.crafting.InfusionRecipe}: the item on the central pedestal, the items on the
 * pedestals around it and essentia from nearby jars become the result.
 *
 * <p>JSON ({@code "type": "thaumcraft:infusion"}):
 * <pre>{"research": "CRYSTALFARMER", "instability": 4, "aspects": {"vitreus": 10}, "central": "minecraft:stick",
 *  "components": ["minecraft:wheat_seeds"], "result": {"id": "minecraft:stone"}}</pre>
 *
 * <p>What changes the central item instead of replacing it is a subclass, see {@link InfusionUpgradeRecipe}, {@link InfusionEnchantmentRecipe} and {@link InfusionRunicAugmentRecipe}.
 */
public class InfusionRecipe implements Recipe<InfusionRecipe.Input> {

    public static final MapCodec<InfusionRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("research", "").forGetter(InfusionRecipe::research),
            Codec.INT.optionalFieldOf("instability", 0).forGetter(InfusionRecipe::instability),
            AspectEntry.ASPECT_MAP_CODEC.fieldOf("aspects").forGetter(InfusionRecipe::aspects),
            Ingredient.CODEC.fieldOf("central").forGetter(InfusionRecipe::central),
            Ingredient.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("components").forGetter(InfusionRecipe::components),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result)
    ).apply(i, InfusionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InfusionRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, InfusionRecipe::research,
            ByteBufCodecs.VAR_INT, InfusionRecipe::instability,
            AspectList.STREAM_CODEC.cast(), InfusionRecipe::aspects,
            Ingredient.CONTENTS_STREAM_CODEC, InfusionRecipe::central,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), InfusionRecipe::components,
            ItemStackTemplate.STREAM_CODEC, r -> r.result,
            InfusionRecipe::new);

    private final String research;
    private final int instability;
    private final AspectList aspects;
    private final Ingredient central;
    private final List<Ingredient> components;
    private final @Nullable ItemStackTemplate result;

    /** @param result null only in subclasses that make their own */
    public InfusionRecipe(String research, int instability, AspectList aspects, Ingredient central,
            List<Ingredient> components, @Nullable ItemStackTemplate result) {
        this.research = research;
        this.instability = instability;
        this.aspects = aspects;
        this.central = central;
        this.components = components;
        this.result = result;
    }

    public String research() {
        return this.research;
    }

    public int instability() {
        return this.instability;
    }

    public AspectList aspects() {
        return this.aspects;
    }

    public Ingredient central() {
        return this.central;
    }

    public List<Ingredient> components() {
        return this.components;
    }

    /** How unstable it is with these very items. */
    public int getInstability(Input input) {
        return this.instability;
    }

    /** The essentia for these very items. */
    public AspectList getAspects(Input input) {
        return this.aspects;
    }

    /** The result as the book shows it. */
    public ItemStack getRecipeOutput() {
        return this.result.create();
    }

    /** The central item and everything on the surrounding pedestals, in any order. */
    public record Input(ItemStack central, List<ItemStack> components) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? this.central : this.components.get(index - 1);
        }

        @Override
        public int size() {
            return this.components.size() + 1;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return this.central.test(input.central()) && RecipeMatcher.findMatches(input.components(), this.components) != null;
    }

    @Override
    public ItemStack assemble(Input input) {
        return this.getRecipeOutput();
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
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<? extends InfusionRecipe> getSerializer() {
        return ModRecipes.INFUSION_SERIALIZER.get();
    }

    @Override
    public RecipeType<InfusionRecipe> getType() {
        return ModRecipes.INFUSION_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipes.INFUSION_CATEGORY.get();
    }
}
