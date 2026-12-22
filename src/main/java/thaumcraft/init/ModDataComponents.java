package thaumcraft.init;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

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

    private ModDataComponents() {}
}
