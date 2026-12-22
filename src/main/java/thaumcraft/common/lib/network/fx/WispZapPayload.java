package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXWispZap: a bolt from one entity to another, in the colour of the wisp. */
public record WispZapPayload(int source, int target) implements CustomPacketPayload {
    public static final Type<WispZapPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_wisp_zap"));
    public static final StreamCodec<ByteBuf, WispZapPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WispZapPayload::source, ByteBufCodecs.VAR_INT, WispZapPayload::target, WispZapPayload::new);

    @Override
    public Type<WispZapPayload> type() {
        return TYPE;
    }
}
