package thaumcraft.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** How the biomes of 1.12 spread their plants: at any height, up to so many times that of the ground and some more. Most miss. */
public class RandomHeightPlacement extends PlacementModifier {
    private static final MapCodec<RandomHeightPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("times").forGetter(p -> p.times),
            Codec.INT.fieldOf("more").forGetter(p -> p.more)).apply(i, RandomHeightPlacement::new));
    private static final Supplier<PlacementModifierType<RandomHeightPlacement>> TYPE = OreCountPlacement.TYPES.register("random_height", () -> () -> CODEC);

    private final int times;
    private final int more;

    private RandomHeightPlacement(int times, int more) {
        this.times = times;
        this.more = more;
    }

    /** So that it is registered. */
    public static void init() {}

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
        int height = context.getHeight(Heightmap.Types.MOTION_BLOCKING, origin.getX(), origin.getZ()) * this.times + this.more;
        return height > 0 ? Stream.of(origin.atY(random.nextInt(height))) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE.get();
    }
}
