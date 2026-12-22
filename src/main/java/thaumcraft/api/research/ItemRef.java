package thaumcraft.api.research;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** An item ({@code ns:name}) or item tag ({@code #ns:name}) named in a research entry. */
public final class ItemRef {
    public static boolean matches(String ref, ItemStack stack) {
        return ref.startsWith("#")
                ? stack.is(TagKey.create(Registries.ITEM, Identifier.parse(ref.substring(1))))
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(Identifier.parse(ref));
    }

    public static List<ItemStack> stacks(String ref) {
        if (!ref.startsWith("#")) {
            return List.of(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(ref))));
        }
        return BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, Identifier.parse(ref.substring(1))))
                .map(set -> set.stream().map(ItemStack::new).toList()).orElse(List.of());
    }

    private ItemRef() {}
}
