package thaumcraft.init;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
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

    /** Flies to a target, which is given as the way there in place of the speed. */
    public static final Supplier<ParticleType<ColorParticleOption>> INFUSION_SPARKLE = colored("infusion_sparkle");
    /** Crumbs of an item, flying the same way. */
    public static final Supplier<ParticleType<ItemParticleOption>> INFUSION_ITEM = withOptions("infusion_item",
            ItemParticleOption::codec, ItemParticleOption::streamCodec);
    public static final Supplier<ParticleType<ColorParticleOption>> BLOCK_RUNES = colored("block_runes");
    public static final Supplier<ParticleType<ColorParticleOption>> SPARK = colored("spark");

    /** Twinkles in place. */
    public static final Supplier<ParticleType<ColorParticleOption>> SPARKLE = colored("sparkle");

    public static ColorParticleOption colored(Supplier<ParticleType<ColorParticleOption>> type, float r, float g, float b) {
        return ColorParticleOption.create(type.get(), r, g, b);
    }

    public static ColorParticleOption sparkle(int rgb) {
        return ColorParticleOption.create(INFUSION_SPARKLE.get(), ARGB.opaque(rgb));
    }

    /** The purple of instability. */
    public static ColorParticleOption spark(RandomSource random) {
        return colored(SPARK, 0.7F + random.nextFloat() * 0.1F, 0.1F, 0.65F + random.nextFloat() * 0.1F);
    }

    private static Supplier<SimpleParticleType> simple(String name) {
        return PARTICLE_TYPES.register(name, () -> new SimpleParticleType(false));
    }

    private static Supplier<ParticleType<ColorParticleOption>> colored(String name) {
        return withOptions(name, ColorParticleOption::codec, ColorParticleOption::streamCodec);
    }

    private static <T extends ParticleOptions> Supplier<ParticleType<T>> withOptions(String name,
            Function<ParticleType<T>, MapCodec<T>> codec, Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> streamCodec) {
        return PARTICLE_TYPES.register(name, () -> new ParticleType<T>(false) {
            @Override
            public MapCodec<T> codec() {
                return codec.apply(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec.apply(this);
            }
        });
    }

    private ModParticles() {}
}
