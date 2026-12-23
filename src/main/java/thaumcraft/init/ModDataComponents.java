package thaumcraft.init;

import java.util.List;
import java.util.function.Supplier;
import com.mojang.serialization.Codec;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;



/** Item data components replacing the 1.12.2 item NBT tags. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Thaumcraft.MODID);

    /** 1.12 NBT "Aspects" list on essentia containers (vis crystals, phials, labels...). Never mutate a stored value. */
    public static final Supplier<DataComponentType<AspectList>> ASPECTS = DATA_COMPONENTS.registerComponentType("aspects",
            b -> b.persistent(AspectList.CODEC).networkSynchronized(AspectList.STREAM_CODEC).cacheEncoding());

    /** 1.12 NBT "AspectFilter" of a labelled jar. */
    public static final Supplier<DataComponentType<Aspect>> ASPECT_FILTER = DATA_COMPONENTS.registerComponentType("aspect_filter",
            b -> b.persistent(Aspect.CODEC).networkSynchronized(Aspect.STREAM_CODEC));

    /** 1.12 NBT "xp" of a brain in a jar. */
    public static final Supplier<DataComponentType<Integer>> BRAIN_XP = DATA_COMPONENTS.registerComponentType("brain_xp",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "linkX" to "linkDim": the mirror that a mirror or a hand mirror leads to. */
    public static final Supplier<DataComponentType<GlobalPos>> MIRROR_LINK = DATA_COMPONENTS.registerComponentType("mirror_link",
            b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    /** 1.12 NBT "tc.charge": the vis in an IRechargable. */
    public static final Supplier<DataComponentType<Integer>> CHARGE = DATA_COMPONENTS.registerComponentType("charge",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "energy": seconds until the boots of the traveller use up the next vis. */
    public static final Supplier<DataComponentType<Integer>> ENERGY = DATA_COMPONENTS.registerComponentType("energy",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "infench". */
    public static final Supplier<DataComponentType<List<EnumInfusionEnchantment.Entry>>> INFUSION_ENCHANTMENTS = DATA_COMPONENTS.registerComponentType("infusion_enchantments",
            b -> b.persistent(EnumInfusionEnchantment.Entry.CODEC.listOf()).networkSynchronized(EnumInfusionEnchantment.Entry.STREAM_CODEC.apply(ByteBufCodecs.list())));

    /** 1.12 NBT "TC.WARP": what infusion enchantments did to the item. */
    public static final Supplier<DataComponentType<Integer>> WARP = DATA_COMPONENTS.registerComponentType("warp",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "or": which way the elemental shovel lays its blocks. */
    public static final Supplier<DataComponentType<Integer>> ORIENTATION = DATA_COMPONENTS.registerComponentType("orientation",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "goggles" of a fortress helmet: it works as Goggles of Revealing. */
    public static final Supplier<DataComponentType<Unit>> GOGGLES = DATA_COMPONENTS.registerComponentType("goggles",
            b -> b.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));
    /** 1.12 NBT "mask" of a fortress helmet, see {@link thaumcraft.common.items.armor.ItemFortressArmor}. */
    public static final Supplier<DataComponentType<Integer>> MASK = DATA_COMPONENTS.registerComponentType("mask",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "TC.RUNIC": the runic shield of a piece of armor or a bauble. */
    public static final Supplier<DataComponentType<Integer>> RUNIC = DATA_COMPONENTS.registerComponentType("runic",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "type" of the verdant charm, see {@link thaumcraft.common.items.baubles.ItemVerdantCharm}. */
    public static final Supplier<DataComponentType<Integer>> CHARM_TYPE = DATA_COMPONENTS.registerComponentType("charm_type",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** 1.12 NBT "package" of a focus, see {@link thaumcraft.api.casters.FocusPackage}. Not to be changed in place. */
    public static final Supplier<DataComponentType<CompoundTag>> FOCUS_PACKAGE = DATA_COMPONENTS.registerComponentType("focus_package",
            b -> b.persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /** 1.12 NBT "focus" of a gauntlet. */
    public static final Supplier<DataComponentType<ItemStackTemplate>> FOCUS = DATA_COMPONENTS.registerComponentType("focus",
            b -> b.persistent(ItemStackTemplate.CODEC).networkSynchronized(ItemStackTemplate.STREAM_CODEC));

    /** 1.12 NBT "picked" of a gauntlet: the block that its exchange focus lays. */
    public static final Supplier<DataComponentType<ItemStackTemplate>> PICKED = DATA_COMPONENTS.registerComponentType("picked",
            b -> b.persistent(ItemStackTemplate.CODEC).networkSynchronized(ItemStackTemplate.STREAM_CODEC));

    /** 1.12 NBT "areax", "areay", "areaz" and "aread" of a gauntlet: the reach of its plan focus. */
    public static final Supplier<DataComponentType<CasterManager.Area>> AREA = DATA_COMPONENTS.registerComponentType("area",
            b -> b.persistent(CasterManager.Area.CODEC).networkSynchronized(CasterManager.Area.STREAM_CODEC));

    /** What is in a focus pouch. */
    public static final Supplier<DataComponentType<ItemContainerContents>> FOCI = DATA_COMPONENTS.registerComponentType("foci",
            b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /** 1.12 NBT "loaded" of a grappler: its globe is out. */
    public static final Supplier<DataComponentType<Unit>> LOADED = DATA_COMPONENTS.registerComponentType("loaded",
            b -> b.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** 1.12 NBT "props" of a golem in the pocket, see {@link thaumcraft.common.golems.GolemProperties}. */
    public static final Supplier<DataComponentType<Long>> GOLEM_PROPS = DATA_COMPONENTS.registerComponentType("golem_props",
            b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** 1.12 NBT "xp" of a golem in the pocket: the experience since its last rank. */
    public static final Supplier<DataComponentType<Integer>> GOLEM_XP = DATA_COMPONENTS.registerComponentType("golem_xp",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {}
}
