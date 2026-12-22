package thaumcraft.api.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModRecipes;

/**
 * Port of 1.12.2 InfusionEnchantmentRecipe: puts an infusion enchantment on the central item, or raises its level.
 * Each level costs as much as the first once more, every other infusion enchantment on the item a third of that.
 *
 * <p>JSON ({@code "type": "thaumcraft:infusion_enchantment"}), where {@code central} is only what the book shows:
 * <pre>{"enchantment": "arcing", "aspects": {"potentia": 40}, "central": "minecraft:wooden_sword",
 *  "components": ["minecraft:enchanted_book"]}</pre>
 */
public class InfusionEnchantmentRecipe extends InfusionRecipe {
    private static final int INSTABILITY = 4;

    public static final MapCodec<InfusionEnchantmentRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            EnumInfusionEnchantment.CODEC.fieldOf("enchantment").forGetter(r -> r.enchantment),
            AspectEntry.ASPECT_MAP_CODEC.fieldOf("aspects").forGetter(InfusionRecipe::aspects),
            Ingredient.CODEC.fieldOf("central").forGetter(InfusionRecipe::central),
            Ingredient.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("components").forGetter(InfusionRecipe::components)
    ).apply(i, InfusionEnchantmentRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InfusionEnchantmentRecipe> STREAM_CODEC = StreamCodec.composite(
            EnumInfusionEnchantment.STREAM_CODEC, r -> r.enchantment,
            AspectList.STREAM_CODEC.cast(), InfusionRecipe::aspects,
            Ingredient.CONTENTS_STREAM_CODEC, InfusionRecipe::central,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), InfusionRecipe::components,
            InfusionEnchantmentRecipe::new);

    private final EnumInfusionEnchantment enchantment;

    public InfusionEnchantmentRecipe(EnumInfusionEnchantment enchantment, AspectList aspects, Ingredient central, List<Ingredient> components) {
        super(enchantment.research, INSTABILITY, aspects, central, components, null);
        this.enchantment = enchantment;
    }

    @Override
    public boolean matches(Input input, Level level) {
        ItemStack central = input.central();
        return EnumInfusionEnchantment.getInfusionEnchantmentLevel(central, this.enchantment) < this.enchantment.maxLevel
                && this.enchantment.fits(central)
                && RecipeMatcher.findMatches(input.components(), this.components()) != null;
    }

    @Override
    public AspectList getAspects(Input input) {
        int level = EnumInfusionEnchantment.getInfusionEnchantmentLevel(input.central(), this.enchantment);
        int others = EnumInfusionEnchantment.getInfusionEnchantments(input.central()).size() - (level > 0 ? 1 : 0);
        float modifier = level + 1 + others * 0.33F;
        AspectList out = new AspectList();
        for (Aspect aspect : this.aspects().getAspects()) {
            out.add(aspect, (int) (this.aspects().getAmount(aspect) * modifier));
        }
        return out;
    }

    /** The more infusion enchantments there are, the likelier the item starts to warp. */
    @Override
    public ItemStack assemble(Input input) {
        ItemStack out = input.central().copy();
        if (RandomSource.create().nextInt(10) < EnumInfusionEnchantment.getInfusionEnchantments(out).size()) {
            out.set(ModDataComponents.WARP.get(), 1 + out.getOrDefault(ModDataComponents.WARP.get(), 0));
        }
        EnumInfusionEnchantment.addInfusionEnchantment(out, this.enchantment,
                EnumInfusionEnchantment.getInfusionEnchantmentLevel(out, this.enchantment) + 1);
        return out;
    }

    @Override
    public ItemStack getRecipeOutput() {
        ItemStack out = new ItemStack(this.central().items().findFirst().orElseThrow());
        EnumInfusionEnchantment.addInfusionEnchantment(out, this.enchantment, 1);
        return out;
    }

    @Override
    public RecipeSerializer<InfusionEnchantmentRecipe> getSerializer() {
        return ModRecipes.INFUSION_ENCHANTMENT_SERIALIZER.get();
    }
}
