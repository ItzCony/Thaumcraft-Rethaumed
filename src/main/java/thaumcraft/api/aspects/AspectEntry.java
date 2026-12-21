package thaumcraft.api.aspects;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;

/**
 * One entry of the {@code thaumcraft:aspects} item data map - the data driven replacement of the 1.12.2
 * {@code ThaumcraftApi.registerObjectTag} / {@code registerComplexObjectTag} calls in ConfigAspects.
 * <p>
 * JSON forms:
 * <ul>
 *   <li>{@code {"terra": 5, "ordo": 1}} - fixed aspects (registerObjectTag)</li>
 *   <li>{@code {"base": "minecraft:clay", "aspects": {...}}} - aspects of another item plus extras
 *       (1.12 {@code new AspectList(new ItemStack(x)).add(...)})</li>
 *   <li>{@code {"aspects": {...}, "generate": true}} - aspects derived from the item's recipes plus extras
 *       (registerComplexObjectTag)</li>
 * </ul>
 */
public record AspectEntry(Optional<Holder<Item>> base, AspectList aspects, boolean generate) {
    /** {@code {"aspect": amount, ...}}, insertion ordered like the 1.12 AspectList. */
    public static final Codec<AspectList> ASPECT_MAP_CODEC = Codec.unboundedMap(Aspect.CODEC, ExtraCodecs.POSITIVE_INT).xmap(
            map -> {
                AspectList list = new AspectList();
                map.forEach(list::add);
                return list;
            },
            list -> list.aspects);

    private static final Codec<AspectEntry> FULL_CODEC = RecordCodecBuilder.create(i -> i.group(
            Item.CODEC.optionalFieldOf("base").forGetter(AspectEntry::base),
            ASPECT_MAP_CODEC.optionalFieldOf("aspects", new AspectList()).forGetter(AspectEntry::aspects),
            Codec.BOOL.optionalFieldOf("generate", false).forGetter(AspectEntry::generate)
    ).apply(i, AspectEntry::new));

    public static final Codec<AspectEntry> CODEC = Codec.either(ASPECT_MAP_CODEC, FULL_CODEC).xmap(
            either -> either.map(AspectEntry::fixed, entry -> entry),
            entry -> entry.isFixed() ? Either.left(entry.aspects) : Either.right(entry));

    public static AspectEntry fixed(AspectList aspects) {
        return new AspectEntry(Optional.empty(), aspects, false);
    }

    public boolean isFixed() {
        return this.base.isEmpty() && !this.generate;
    }
}
