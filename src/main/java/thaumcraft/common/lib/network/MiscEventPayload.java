package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Server to client: what warp makes one hear or see (1.12 PacketMiscEvent): the mist, or else a heartbeat. */
public record MiscEventPayload(boolean mist) implements CustomPacketPayload {
    public static final Type<MiscEventPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "misc_event"));
    public static final StreamCodec<ByteBuf, MiscEventPayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(MiscEventPayload::new, MiscEventPayload::mist);

    @Override
    public Type<MiscEventPayload> type() {
        return TYPE;
    }
}
