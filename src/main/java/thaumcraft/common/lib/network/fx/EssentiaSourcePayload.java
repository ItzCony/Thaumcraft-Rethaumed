package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXEssentiaSource: essentia flows from a source to what draws it. {@code extend}: how many ticks longer. */
public record EssentiaSourcePayload(BlockPos to, BlockPos from, int color, int extend) implements CustomPacketPayload {
    public static final Type<EssentiaSourcePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_essentia_source"));
    public static final StreamCodec<ByteBuf, EssentiaSourcePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, EssentiaSourcePayload::to, BlockPos.STREAM_CODEC, EssentiaSourcePayload::from,
            ByteBufCodecs.INT, EssentiaSourcePayload::color, ByteBufCodecs.VAR_INT, EssentiaSourcePayload::extend, EssentiaSourcePayload::new);

    @Override
    public Type<EssentiaSourcePayload> type() {
        return TYPE;
    }
}
