package thaumcraft.api.capabilities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.Mth;

/**
 * Port of 1.12.2 IPlayerWarp / PlayerWarp: how much forbidden knowledge has bent the player's mind. Server side only.
 * TODO(warp): the 1.12 counter that sets off warp events, and syncing for the sanity checker.
 */
public record PlayerWarp(int permanent, int normal, int temporary) {
    private static final int MAX = 500;

    public static final MapCodec<PlayerWarp> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("permanent", 0).forGetter(PlayerWarp::permanent),
            Codec.INT.optionalFieldOf("normal", 0).forGetter(PlayerWarp::normal),
            Codec.INT.optionalFieldOf("temporary", 0).forGetter(PlayerWarp::temporary)
    ).apply(i, PlayerWarp::new));

    /** Permanent warp never leaves, normal warp can be washed off, temporary warp fades by itself. */
    public enum WarpType {
        PERMANENT("tc.addwarp"), NORMAL("tc.addwarpsticky"), TEMPORARY("tc.addwarptemp");

        /** Shown to the player who gained it. */
        public final String message;

        WarpType(String message) {
            this.message = message;
        }
    }

    public PlayerWarp() {
        this(0, 0, 0);
    }

    public int get(WarpType type) {
        return switch (type) {
            case PERMANENT -> this.permanent;
            case NORMAL -> this.normal;
            case TEMPORARY -> this.temporary;
        };
    }

    /** @param amount may be negative */
    public PlayerWarp add(WarpType type, int amount) {
        int sum = Mth.clamp(this.get(type) + amount, 0, MAX);
        return switch (type) {
            case PERMANENT -> new PlayerWarp(sum, this.normal, this.temporary);
            case NORMAL -> new PlayerWarp(this.permanent, sum, this.temporary);
            case TEMPORARY -> new PlayerWarp(this.permanent, this.normal, sum);
        };
    }
}
