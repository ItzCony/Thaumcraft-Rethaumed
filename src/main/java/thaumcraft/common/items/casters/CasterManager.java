package thaumcraft.common.items.casters;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.core.NonNullList;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 CasterManager. */
public final class CasterManager {
    /** Asks for the focus to be put away instead of changed. */
    public static final String REMOVE = "REMOVE";

    /** When who may cast again, by entity id. The two sides of a single player game must not share it. */
    private static final Map<Integer, Long> COOLDOWN_SERVER = new HashMap<>();
    private static final Map<Integer, Long> COOLDOWN_CLIENT = new HashMap<>();

    /** Where a focus or a pouch is. @param inPouch the place in the pouch that is there, -1 when it is not in one */
    private record Place(Container container, int slot, int inPouch) {
        ItemStack get() {
            ItemStack stack = this.container.getItem(this.slot);
            return this.inPouch < 0 ? stack : ItemFocusPouch.getInventory(stack).get(this.inPouch);
        }

        void set(ItemStack stack) {
            if (this.inPouch < 0) {
                this.container.setItem(this.slot, stack);
                return;
            }
            ItemStack pouch = this.container.getItem(this.slot).copy();
            NonNullList<ItemStack> foci = ItemFocusPouch.getInventory(pouch);
            foci.set(this.inPouch, stack);
            ItemFocusPouch.setInventory(pouch, foci);
            this.container.setItem(this.slot, pouch);
        }
    }

    /** All foci at hand in their order, those that do the same once. */
    public static SortedMap<String, ItemStack> getFoci(Player player) {
        SortedMap<String, ItemStack> foci = new TreeMap<>();
        findFoci(player, new ArrayList<>()).forEach((key, place) -> foci.put(key, place.get()));
        return foci;
    }

    private static TreeMap<String, Place> findFoci(Player player, List<Place> pouches) {
        TreeMap<String, Place> foci = new TreeMap<>();
        Container baubles = BaublesApi.getBaubles(player);
        for (int slot = 0; slot < baubles.getContainerSize(); slot++) {
            findPouch(new Place(baubles, slot, -1), foci, pouches);
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            Place place = new Place(player.getInventory(), slot, -1);
            findFocus(place, foci);
            findPouch(place, foci, pouches);
        }
        return foci;
    }

    private static void findFocus(Place place, Map<String, Place> foci) {
        ItemStack stack = place.get();
        String key = stack.getItem() instanceof ItemFocus ? ItemFocus.getSortingHelper(stack) : null;
        if (key != null) {
            foci.put(key, place);
        }
    }

    private static void findPouch(Place place, Map<String, Place> foci, List<Place> pouches) {
        if (place.get().getItem() instanceof ItemFocusPouch) {
            pouches.add(place);
            for (int i = 0; i < ItemFocusPouch.SLOTS; i++) {
                findFocus(new Place(place.container(), place.slot(), i), foci);
            }
        }
    }

    /** @param wanted key of the focus, see {@link ItemFocus#getSortingHelper}; without it the next one is taken */
    public static void changeFocus(ItemStack stack, Player player, String wanted) {
        ICaster caster = (ICaster) stack.getItem();
        List<Place> pouches = new ArrayList<>();
        TreeMap<String, Place> foci = findFoci(player, pouches);
        ItemStack held = caster.getFocusStack(stack);
        if (wanted.equals(REMOVE) || foci.isEmpty()) {
            if (!held.isEmpty() && putAway(player, held, pouches)) {
                caster.setFocus(stack, ItemStack.EMPTY);
                player.playSound(ModSounds.TICKS.get(), 0.3F, 0.9F);
            }
            return;
        }
        Map.Entry<String, Place> next = foci.ceilingEntry(wanted);
        Place place = (next == null ? foci.firstEntry() : next).getValue();
        ItemStack focus = place.get().copy();
        place.set(ItemStack.EMPTY);
        player.playSound(ModSounds.TICKS.get(), 0.3F, 1.0F);
        if (held.isEmpty() || putAway(player, held, pouches)) {
            caster.setFocus(stack, focus);
        } else if (!putAway(player, focus, pouches)) {
            place.set(focus);
        }
    }

    /** Into the first pouch with room, or the pack. */
    private static boolean putAway(Player player, ItemStack focus, List<Place> pouches) {
        for (Place pouch : pouches) {
            for (int i = 0; i < ItemFocusPouch.SLOTS; i++) {
                Place place = new Place(pouch.container(), pouch.slot(), i);
                if (place.get().isEmpty()) {
                    place.set(focus.copy());
                    return true;
                }
            }
        }
        return player.getInventory().add(focus.copy());
    }

    static boolean isOnCooldown(LivingEntity caster) {
        return (caster.level().isClientSide() ? COOLDOWN_CLIENT : COOLDOWN_SERVER).getOrDefault(caster.getId(), 0L) > System.currentTimeMillis();
    }

    static void setCooldown(LivingEntity caster, int ticks) {
        (caster.level().isClientSide() ? COOLDOWN_CLIENT : COOLDOWN_SERVER).put(caster.getId(), System.currentTimeMillis() + ticks * 50L);
    }

    /** The part of the vis that worn gear saves; less than nothing for who suffers from vis exhaustion. */
    public static float getTotalVisDiscount(Player player) {
        int total = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = player.getItemBySlot(slot);
            if (slot.isArmor() && stack.getItem() instanceof IVisDiscountGear gear) {
                total += gear.getVisDiscount(stack, player);
            }
        }
        for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
            if (stack.getItem() instanceof IVisDiscountGear gear) {
                total += gear.getVisDiscount(stack, player);
            }
        }
        MobEffectInstance exhaust = player.getEffect(ModMobEffects.VIS_EXHAUST);
        MobEffectInstance infectious = player.getEffect(ModMobEffects.INFECTIOUS_VIS_EXHAUST);
        if (exhaust != null || infectious != null) {
            total -= (Math.max(exhaust == null ? 0 : exhaust.getAmplifier(), infectious == null ? 0 : infectious.getAmplifier()) + 1) * 10;
        }
        return total / 100.0F;
    }

    // ------------------------------------------------------------------ the plan focus

    /**
     * How many blocks it reaches from the middle along each axis.
     *
     * @param dim which of them the key changes: 1 is x, 2 is z, 3 is y and 0 all of them
     */
    public record Area(int x, int y, int z, int dim) {
        /** 1.12 could have been 6 with a potency that it never asked for. */
        private static final int MAX = 3;
        private static final Area DEFAULT = new Area(MAX, MAX, MAX, 0);
        private static final Codec<Integer> SIZE = Codec.intRange(0, MAX);
        public static final Codec<Area> CODEC = RecordCodecBuilder.create(i -> i.group(SIZE.fieldOf("x").forGetter(Area::x),
                SIZE.fieldOf("y").forGetter(Area::y), SIZE.fieldOf("z").forGetter(Area::z), SIZE.fieldOf("dim").forGetter(Area::dim)).apply(i, Area::new));
        public static final StreamCodec<ByteBuf, Area> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Area::x, ByteBufCodecs.VAR_INT, Area::y,
                ByteBufCodecs.VAR_INT, Area::z, ByteBufCodecs.VAR_INT, Area::dim, Area::new);

        private int next(int size, int dim) {
            return this.dim != 0 && this.dim != dim ? size : size >= MAX ? 0 : size + 1;
        }
    }

    public static Area getArea(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.AREA.get(), Area.DEFAULT);
    }

    /** @param mod 0 for another size, 1 for the next axis; with anything else nothing happens */
    public static void toggleMisc(ItemStack stack, int mod) {
        FocusPackage pack = stack.getItem() instanceof ICaster caster ? ItemFocus.getPackage(caster.getFocusStack(stack)) : null;
        if (pack == null || !FocusEngine.doesPackageContainElement(pack, "thaumcraft.PLAN")) {
            return;
        }
        Area area = getArea(stack);
        if (mod == 0) {
            stack.set(ModDataComponents.AREA.get(), new Area(area.next(area.x, 1), area.next(area.y, 3), area.next(area.z, 2), area.dim));
        } else if (mod == 1) {
            stack.set(ModDataComponents.AREA.get(), new Area(area.x, area.y, area.z, (area.dim + 1) % 4));
        }
    }

    private CasterManager() {}
}
