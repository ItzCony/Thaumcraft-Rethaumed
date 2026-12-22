package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXBlockMist: coloured mist rises from a block. */
public record BlockMistPayload(BlockPos pos, int color) implements CustomPacketPayload {
    public static final Type<BlockMistPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_block_mist"));
    public static final StreamCodec<ByteBuf, BlockMistPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BlockMistPayload::pos, ByteBufCodecs.INT, BlockMistPayload::color, BlockMistPayload::new);

    @Override
    public Type<BlockMistPayload> type() {
        return TYPE;
    }
}
