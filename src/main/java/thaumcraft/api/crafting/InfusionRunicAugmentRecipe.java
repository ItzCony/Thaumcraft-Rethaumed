package thaumcraft.api.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.baubles.IBauble;
import thaumcraft.common.lib.events.PlayerEvents;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModRecipes;

/**
 * Port of 1.12.2 InfusionRunicAugmentRecipe: one more runic shield on any armor or bauble. Each needs another one of the last
 * component and twice the essentia.
 *
 * <p>JSON {@code {"type": "thaumcraft:infusion_runic"}}, where {@code central} is only what the book shows. A {@code charge} above
 * 0 is only for the book too, it shows what such an item needs:
 * <pre>{"research": "RUNICSHIELDING", "central": "thaumcraft:ring_mundane", "components": ["thaumcraft:salis_mundus", "#c:gems/amber"], "charge": 1}</pre>
 */
public class InfusionRunicAugmentRecipe extends InfusionRecipe {
    public static final MapCodec<InfusionRunicAugmentRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("research", "").forGetter(InfusionRecipe::research),
            Ingredient.CODEC.fieldOf("central").forGetter(InfusionRecipe::central),
            Ingredient.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("components").forGetter(r -> r.base),
            Codec.INT.optionalFieldOf("charge", 0).forGetter(r -> r.charge)
    ).apply(i, InfusionRunicAugmentRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, InfusionRunicAugmentRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, InfusionRecipe::research,
            Ingredient.CONTENTS_STREAM_CODEC, InfusionRecipe::central,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.base,
            ByteBufCodecs.VAR_INT, r -> r.charge,
            InfusionRunicAugmentRecipe::new);

    private final List<Ingredient> base;
    private final int charge;

    public InfusionRunicAugmentRecipe(String research, Ingredient central, List<Ingredient> components, int charge) {
        super(research, instability(charge), aspects(charge), central, components(components, charge), null);
        this.base = components;
        this.charge = charge;
    }

    private static int instability(int charge) {
        return 5 + charge / 2;
    }

    private static AspectList aspects(int charge) {
        int vis = 20 + (int) (20.0 * Math.pow(2.0, charge));
        return new AspectList().add(Aspect.PROTECT, vis).add(Aspect.CRYSTAL, vis / 2).add(Aspect.ENERGY, vis / 2);
    }

    private static List<Ingredient> components(List<Ingredient> base, int charge) {
        List<Ingredient> components = new ArrayList<>(base);
        for (int i = 0; i < charge; i++) {
            components.add(base.getLast());
        }
        return components;
    }

    private static ItemStack withCharge(ItemStack stack, int charge) {
        stack.set(ModDataComponents.RUNIC.get(), charge);
        return stack;
    }

    @Override
    public boolean matches(Input input, Level level) {
        ItemStack central = input.central();
        return this.charge == 0 && (central.is(ItemTags.ARMOR_ENCHANTABLE) || central.getItem() instanceof IBauble)
                && RecipeMatcher.findMatches(input.components(), components(this.base, PlayerEvents.getRunicCharge(central))) != null;
    }

    @Override
    public int getInstability(Input input) {
        return instability(PlayerEvents.getRunicCharge(input.central()));
    }

    @Override
    public AspectList getAspects(Input input) {
        return aspects(PlayerEvents.getRunicCharge(input.central()));
    }

    @Override
    public ItemStack assemble(Input input) {
        return withCharge(input.central().copy(), PlayerEvents.getRunicCharge(input.central()) + 1);
    }

    @Override
    public ItemStack getRecipeOutput() {
        return withCharge(new ItemStack(this.central().items().findFirst().orElseThrow()), this.charge + 1);
    }

    @Override
    public RecipeSerializer<InfusionRunicAugmentRecipe> getSerializer() {
        return ModRecipes.INFUSION_RUNIC_SERIALIZER.get();
    }
}
