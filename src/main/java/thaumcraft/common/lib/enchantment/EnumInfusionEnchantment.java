package thaumcraft.common.lib.enchantment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 EnumInfusionEnchantment. Those of armor and of rechargeable things had no recipe and no effect. */
public enum EnumInfusionEnchantment implements StringRepresentable {
    COLLECTOR(Set.of("axe", "pickaxe", "shovel", "weapon"), 1, "INFUSIONENCHANTMENT"),
    DESTRUCTIVE(Set.of("axe", "pickaxe", "shovel"), 1, "INFUSIONENCHANTMENT"),
    BURROWING(Set.of("axe", "pickaxe"), 1, "INFUSIONENCHANTMENT"),
    SOUNDING(Set.of("pickaxe"), 4, "INFUSIONENCHANTMENT"),
    REFINING(Set.of("pickaxe"), 4, "INFUSIONENCHANTMENT"),
    ARCING(Set.of("weapon"), 4, "INFUSIONENCHANTMENT"),
    ESSENCE(Set.of("weapon"), 5, "INFUSIONENCHANTMENT"),
    VISBATTERY(Set.of("chargable"), 3, "?"),
    VISCHARGE(Set.of("chargable"), 1, "?"),
    SWIFT(Set.of("boots"), 4, "IEARMOR"),
    AGILE(Set.of("legs"), 1, "IEARMOR"),
    INFESTED(Set.of("chest"), 1, "IETAINT"),
    LAMPLIGHT(Set.of("axe", "pickaxe", "shovel"), 1, "INFUSIONENCHANTMENT");

    public static final Codec<EnumInfusionEnchantment> CODEC = StringRepresentable.fromEnum(EnumInfusionEnchantment::values);
    public static final StreamCodec<ByteBuf, EnumInfusionEnchantment> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> values()[i], EnumInfusionEnchantment::ordinal);

    /** One entry of the 1.12 NBT list "infench". */
    public record Entry(EnumInfusionEnchantment id, int lvl) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                EnumInfusionEnchantment.CODEC.fieldOf("id").forGetter(Entry::id),
                Codec.INT.fieldOf("lvl").forGetter(Entry::lvl)
        ).apply(i, Entry::new));
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                EnumInfusionEnchantment.STREAM_CODEC, Entry::id, ByteBufCodecs.VAR_INT, Entry::lvl, Entry::new);
    }

    private final Set<String> toolClasses;
    public final int maxLevel;
    public final String research;

    EnumInfusionEnchantment(Set<String> toolClasses, int maxLevel, String research) {
        this.toolClasses = toolClasses;
        this.maxLevel = maxLevel;
        this.research = research;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Whether it can be put on such an item. A weapon is all that hits harder than a hand, most tools too. */
    public boolean fits(ItemStack stack) {
        if (this.toolClasses.contains("weapon")) {
            boolean[] weapon = new boolean[1];
            stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> weapon[0] |= attribute.is(Attributes.ATTACK_DAMAGE));
            if (weapon[0]) {
                return true;
            }
        }
        return this.toolClasses.contains("axe") && stack.is(ItemTags.AXES)
                || this.toolClasses.contains("pickaxe") && stack.is(ItemTags.PICKAXES)
                || this.toolClasses.contains("shovel") && stack.is(ItemTags.SHOVELS);
    }

    public static List<Entry> getInfusionEnchantments(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.INFUSION_ENCHANTMENTS.get(), List.of());
    }

    /** 0 when the item does not have it. */
    public static int getInfusionEnchantmentLevel(ItemStack stack, EnumInfusionEnchantment enchantment) {
        for (Entry entry : getInfusionEnchantments(stack)) {
            if (entry.id == enchantment) {
                return entry.lvl;
            }
        }
        return 0;
    }

    /** Never lowers a level. */
    public static void addInfusionEnchantment(ItemStack stack, EnumInfusionEnchantment enchantment, int level) {
        if (stack.isEmpty() || level > enchantment.maxLevel || level <= getInfusionEnchantmentLevel(stack, enchantment)) {
            return;
        }
        List<Entry> entries = new ArrayList<>(getInfusionEnchantments(stack));
        Entry added = new Entry(enchantment, level);
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id == enchantment) {
                entries.set(i, added);
                stack.set(ModDataComponents.INFUSION_ENCHANTMENTS.get(), List.copyOf(entries));
                return;
            }
        }
        entries.add(added);
        stack.set(ModDataComponents.INFUSION_ENCHANTMENTS.get(), List.copyOf(entries));
    }
}
