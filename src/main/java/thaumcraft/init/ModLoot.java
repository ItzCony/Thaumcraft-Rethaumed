package thaumcraft.init;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;

/** What the 1.12 getDrops of the ores did and loot tables cannot. */
public final class ModLoot {
    public static final DeferredRegister<MapCodec<? extends LootItemCondition>> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, Thaumcraft.MODID);
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Thaumcraft.MODID);

    private static final Supplier<MapCodec<TagFilled>> TAG_FILLED = CONDITIONS.register("tag_filled", () -> TagFilled.CODEC);
    private static final Supplier<MapCodec<ReplaceEach>> REPLACE_EACH = MODIFIERS.register("replace_each", () -> ReplaceEach.CODEC);

    /** Some mod has such an item (1.12 ModConfig.foundTinIngot and the like). */
    private record TagFilled(TagKey<Item> tag) implements LootItemCondition {
        static final MapCodec<TagFilled> CODEC = TagKey.codec(Registries.ITEM).fieldOf("tag").xmap(TagFilled::new, TagFilled::tag);

        @Override
        public MapCodec<TagFilled> codec() {
            return CODEC;
        }

        @Override
        public boolean test(LootContext context) {
            return BuiltInRegistries.ITEM.getTagOrEmpty(this.tag).iterator().hasNext();
        }
    }

    /** Every single dropped item may turn into another one. */
    private static final class ReplaceEach extends LootModifier {
        static final MapCodec<ReplaceEach> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(m -> m.item),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("replacement").forGetter(m -> m.replacement),
                Codec.FLOAT.fieldOf("chance").forGetter(m -> m.chance))).apply(i, ReplaceEach::new));
        private final Item item;
        private final Item replacement;
        private final float chance;

        ReplaceEach(LootItemCondition[] conditions, int priority, Item item, Item replacement, float chance) {
            super(conditions, priority);
            this.item = item;
            this.replacement = replacement;
            this.chance = chance;
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            int lucky = 0;
            for (ItemStack stack : loot) {
                if (stack.is(this.item)) {
                    int before = lucky;
                    for (int n = stack.getCount(); n > 0; n--) {
                        lucky += context.getRandom().nextFloat() < this.chance ? 1 : 0;
                    }
                    stack.shrink(lucky - before);
                }
            }
            loot.removeIf(ItemStack::isEmpty);
            for (; lucky > 0; lucky--) {
                loot.add(new ItemStack(this.replacement));
            }
            return loot;
        }

        @Override
        public MapCodec<ReplaceEach> codec() {
            return CODEC;
        }
    }

    private ModLoot() {}
}
