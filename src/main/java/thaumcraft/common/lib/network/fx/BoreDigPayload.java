package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXBoreDig: the crumbs of a block that fly to the bore until it breaks. */
public record BoreDigPayload(BlockPos pos, int bore, int delay) implements CustomPacketPayload {
    public static final Type<BoreDigPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_bore_dig"));
    public static final StreamCodec<ByteBuf, BoreDigPayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, BoreDigPayload::pos,
            ByteBufCodecs.VAR_INT, BoreDigPayload::bore, ByteBufCodecs.VAR_INT, BoreDigPayload::delay, BoreDigPayload::new);

    @Override
    public Type<BoreDigPayload> type() {
        return TYPE;
    }
}
