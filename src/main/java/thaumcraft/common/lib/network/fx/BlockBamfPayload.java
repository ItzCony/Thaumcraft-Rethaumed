package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXBlockBamf: a puff of smoke, purple without a colour of its own. */
public record BlockBamfPayload(Vec3 at, Optional<Integer> color, boolean sound, boolean flair, Optional<Direction> side) implements CustomPacketPayload {
    public static final Type<BlockBamfPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_block_bamf"));
    public static final StreamCodec<ByteBuf, BlockBamfPayload> STREAM_CODEC = StreamCodec.composite(
            Vec3.STREAM_CODEC, BlockBamfPayload::at, ByteBufCodecs.optional(ByteBufCodecs.INT), BlockBamfPayload::color,
            ByteBufCodecs.BOOL, BlockBamfPayload::sound, ByteBufCodecs.BOOL, BlockBamfPayload::flair,
            ByteBufCodecs.optional(Direction.STREAM_CODEC), BlockBamfPayload::side, BlockBamfPayload::new);

    public BlockBamfPayload(BlockPos pos, boolean sound, boolean flair) {
        this(Vec3.atCenterOf(pos), Optional.empty(), sound, flair, Optional.empty());
    }

    @Override
    public Type<BlockBamfPayload> type() {
        return TYPE;
    }
}
