package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Server to client: what warp makes one hear or see (1.12 PacketMiscEvent): the mist, or else a heartbeat. */
public record MiscEventPayload(int mist) implements CustomPacketPayload {
    /** Of warp, and of a guardian nearby. */
    public static final int LONG_MIST = 2400;
    public static final int SHORT_MIST = 200;
    public static final int HEARTBEAT = 0;
    public static final Type<MiscEventPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "misc_event"));
    public static final StreamCodec<ByteBuf, MiscEventPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(MiscEventPayload::new, MiscEventPayload::mist);

    @Override
    public Type<MiscEventPayload> type() {
        return TYPE;
    }
}
