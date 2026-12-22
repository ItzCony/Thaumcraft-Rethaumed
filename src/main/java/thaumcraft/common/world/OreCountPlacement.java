package thaumcraft.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModConfig;

/** How often to try an ore in a chunk: a number that the config scales or switches off, and none in blacklisted places. */
public class OreCountPlacement extends PlacementModifier {
    public static final DeferredRegister<PlacementModifierType<?>> TYPES =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, Thaumcraft.MODID);
    private static final MapCodec<OreCountPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ore.CODEC.fieldOf("ore").forGetter(p -> p.ore),
            Codec.INT.fieldOf("count").forGetter(p -> p.count)).apply(i, OreCountPlacement::new));
    private static final Supplier<PlacementModifierType<OreCountPlacement>> TYPE = TYPES.register("ore_count", () -> () -> CODEC);

    private enum Ore implements StringRepresentable {
        CINNABAR("cinnabar", ModConfig.GENERATE_CINNABAR),
        QUARTZ("quartz", ModConfig.GENERATE_QUARTZ),
        AMBER("amber", ModConfig.GENERATE_AMBER);

        static final Codec<Ore> CODEC = StringRepresentable.fromEnum(Ore::values);
        final String name;
        final BooleanValue enabled;

        Ore(String name, BooleanValue enabled) {
            this.name = name;
            this.enabled = enabled;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    private final Ore ore;
    private final int count;

    private OreCountPlacement(Ore ore, int count) {
        this.ore = ore;
        this.count = count;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
        if (!this.ore.enabled.get() || BiomeHandler.hasNoOres(context.getLevel(), origin)) {
            return Stream.empty();
        }
        return IntStream.range(0, Math.round(this.count * ModConfig.ORE_DENSITY.get() / 100.0F)).mapToObj(i -> origin);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE.get();
    }
}
