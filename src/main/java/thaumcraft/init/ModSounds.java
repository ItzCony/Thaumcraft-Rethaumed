package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;

/** Port of the 1.12.2 SoundsTC registrations (only the sounds used by ported content so far). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, Thaumcraft.MODID);

    public static final Supplier<SoundEvent> BUBBLE = register("bubble");
    public static final Supplier<SoundEvent> SPILL = register("spill");
    public static final Supplier<SoundEvent> DUST = register("dust");
    public static final Supplier<SoundEvent> POOF = register("poof");

    private static Supplier<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, name)));
    }

    private ModSounds() {}
}
