package thaumcraft.api.capabilities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Port of 1.12.2 IPlayerWarp / PlayerWarp: how much forbidden knowledge has bent the player's mind.
 *
 * @param counter how close the next warp event is; every gain of warp winds it up, every event lets it run down
 */
public record PlayerWarp(int permanent, int normal, int temporary, int counter) {
    private static final int MAX = 500;
    public static final MapCodec<PlayerWarp> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("permanent", 0).forGetter(PlayerWarp::permanent),
            Codec.INT.optionalFieldOf("normal", 0).forGetter(PlayerWarp::normal),
            Codec.INT.optionalFieldOf("temporary", 0).forGetter(PlayerWarp::temporary),
            Codec.INT.optionalFieldOf("counter", 0).forGetter(PlayerWarp::counter)
    ).apply(i, PlayerWarp::new));
    public static final StreamCodec<ByteBuf, PlayerWarp> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayerWarp::permanent,
            ByteBufCodecs.VAR_INT, PlayerWarp::normal,
            ByteBufCodecs.VAR_INT, PlayerWarp::temporary,
            ByteBufCodecs.VAR_INT, PlayerWarp::counter,
            PlayerWarp::new);

    /** Permanent warp never leaves, normal warp can be washed off, temporary warp fades by itself. */
    public enum WarpType { PERMANENT, NORMAL, TEMPORARY }

    public PlayerWarp() {
        this(0, 0, 0, 0);
    }

    public int get(WarpType type) {
        return switch (type) {
            case PERMANENT -> this.permanent;
            case NORMAL -> this.normal;
            case TEMPORARY -> this.temporary;
        };
    }

    public int total() {
        return this.permanent + this.normal + this.temporary;
    }

    /** 1.12 getActualWarp: all but the temporary. */
    public int actual() {
        return this.permanent + this.normal;
    }

    /** @param amount may be negative */
    public PlayerWarp add(WarpType type, int amount) {
        int sum = Mth.clamp(this.get(type) + amount, 0, MAX);
        return switch (type) {
            case PERMANENT -> new PlayerWarp(sum, this.normal, this.temporary, this.counter);
            case NORMAL -> new PlayerWarp(this.permanent, sum, this.temporary, this.counter);
            case TEMPORARY -> new PlayerWarp(this.permanent, this.normal, sum, this.counter);
        };
    }

    public PlayerWarp withCounter(int counter) {
        return new PlayerWarp(this.permanent, this.normal, this.temporary, counter);
    }
}
