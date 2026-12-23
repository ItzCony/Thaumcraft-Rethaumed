package thaumcraft.api.golems.parts;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;

/** What GolemHead, GolemArm, GolemLeg and GolemAddon of 1.12.2 have in common. */
public abstract class GolemPart<F extends IGenericFunction> {
    /** 1.12 "base" and "mech": what the material of the golem asks for. */
    public static final Function<GolemMaterial, ItemStack> BASE = material -> material.componentBase.get();
    public static final Function<GolemMaterial, ItemStack> MECH = material -> material.componentMechanism.get();

    public final String key;
    public final List<String> research;
    public final Identifier icon;
    public final @Nullable PartModel model;
    public final List<Function<GolemMaterial, ItemStack>> components;
    public final @Nullable F function;
    public final List<EnumGolemTrait> traits;
    private final String kind;
    private byte id;

    protected GolemPart(String kind, String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, @Nullable F function, EnumGolemTrait... traits) {
        this.kind = kind;
        this.key = key;
        this.research = research;
        this.icon = icon;
        this.model = model;
        this.components = components;
        this.function = function;
        this.traits = List.of(traits);
    }

    /** The place in the list is what a golem remembers. */
    protected static <P extends GolemPart<?>> void add(List<P> parts, P part) {
        ((GolemPart<?>) part).id = (byte) parts.size();
        parts.add(part);
    }

    public byte getId() {
        return this.id;
    }

    public Component getLocalizedName() {
        return Component.translatable("golem." + this.kind + "." + this.key.toLowerCase(Locale.ROOT));
    }

    public Component getLocalizedDescription() {
        return Component.translatable("golem." + this.kind + ".text." + this.key.toLowerCase(Locale.ROOT));
    }
}
