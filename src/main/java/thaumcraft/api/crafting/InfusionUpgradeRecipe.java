package thaumcraft.api.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModRecipes;

/**
 * The 1.12.2 infusion whose result was a tag: it adds something to the central item, which stays what it is.
 *
 * <p>JSON {@code "type": "thaumcraft:infusion_upgrade"}, as an infusion but with {@code adds} for the result:
 * <pre>{"adds": {"thaumcraft:mask": 1}}</pre>
 */
public class InfusionUpgradeRecipe extends InfusionRecipe {
    public static final MapCodec<InfusionUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("research", "").forGetter(InfusionRecipe::research),
            Codec.INT.optionalFieldOf("instability", 0).forGetter(InfusionRecipe::instability),
            AspectEntry.ASPECT_MAP_CODEC.fieldOf("aspects").forGetter(InfusionRecipe::aspects),
            Ingredient.CODEC.fieldOf("central").forGetter(InfusionRecipe::central),
            Ingredient.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("components").forGetter(InfusionRecipe::components),
            DataComponentPatch.CODEC.fieldOf("adds").forGetter(r -> r.adds)
    ).apply(i, InfusionUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InfusionUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, InfusionRecipe::research,
            ByteBufCodecs.VAR_INT, InfusionRecipe::instability,
            AspectList.STREAM_CODEC.cast(), InfusionRecipe::aspects,
            Ingredient.CONTENTS_STREAM_CODEC, InfusionRecipe::central,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), InfusionRecipe::components,
            DataComponentPatch.STREAM_CODEC, r -> r.adds,
            InfusionUpgradeRecipe::new);

    private final DataComponentPatch adds;

    public InfusionUpgradeRecipe(String research, int instability, AspectList aspects, Ingredient central, List<Ingredient> components, DataComponentPatch adds) {
        super(research, instability, aspects, central, components, null);
        this.adds = adds;
    }

    private ItemStack upgrade(ItemStack stack) {
        stack.applyComponents(this.adds);
        return stack;
    }

    @Override
    public ItemStack assemble(Input input) {
        return this.upgrade(input.central().copy());
    }

    @Override
    public ItemStack getRecipeOutput() {
        return this.upgrade(new ItemStack(this.central().items().findFirst().orElseThrow()));
    }

    @Override
    public RecipeSerializer<InfusionUpgradeRecipe> getSerializer() {
        return ModRecipes.INFUSION_UPGRADE_SERIALIZER.get();
    }
}
