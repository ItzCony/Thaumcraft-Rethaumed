package thaumcraft.api.golems.seals;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;

/** Port of 1.12.2 SealPos: a side of a block. */
public record SealPos(BlockPos pos, Direction face) {
    public static final StreamCodec<ByteBuf, SealPos> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, SealPos::pos, Direction.STREAM_CODEC, SealPos::face, SealPos::new);
}
