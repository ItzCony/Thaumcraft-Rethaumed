package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXScanSource: shows the ores around a block. */
public record ScanSourcePayload(BlockPos pos, int size) implements CustomPacketPayload {
    public static final Type<ScanSourcePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_scan_source"));
    public static final StreamCodec<ByteBuf, ScanSourcePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ScanSourcePayload::pos, ByteBufCodecs.VAR_INT, ScanSourcePayload::size, ScanSourcePayload::new);

    @Override
    public Type<ScanSourcePayload> type() {
        return TYPE;
    }
}
