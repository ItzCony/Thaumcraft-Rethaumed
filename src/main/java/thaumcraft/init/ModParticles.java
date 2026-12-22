package thaumcraft.init;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;

/** Particle types for the effects of 1.12.2 FXDispatcher; their looks are in {@link thaumcraft.client.fx.FXGeneric}. */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Thaumcraft.MODID);

    public static final Supplier<ParticleType<ColorParticleOption>> NITOR_FLAME = colored("nitor_flame");
    public static final Supplier<SimpleParticleType> NITOR_CORE = simple("nitor_core");
    /** Dark trail of a thrown alumentum. */
    public static final Supplier<ParticleType<ColorParticleOption>> ALUMENTUM_TRAIL = colored("alumentum_trail");
    public static final Supplier<SimpleParticleType> ALUMENTUM_SPARK = simple("alumentum_spark");

    /** Drifting glimmer of the magical plants. */
    public static final Supplier<ParticleType<ColorParticleOption>> WISPY_MOTE = colored("wispy_mote");

    private static Supplier<SimpleParticleType> simple(String name) {
        return PARTICLE_TYPES.register(name, () -> new SimpleParticleType(false));
    }

    private static Supplier<ParticleType<ColorParticleOption>> colored(String name) {
        return PARTICLE_TYPES.register(name, () -> new ParticleType<ColorParticleOption>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        });
    }

    private ModParticles() {}
}
