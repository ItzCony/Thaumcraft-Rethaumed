package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Client to server: the player opened a new entry, or pressed "complete" on its current stage (1.12 PacketSyncProgressToServer). */
public record ResearchProgressPayload(String key) implements CustomPacketPayload {
    public static final Type<ResearchProgressPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research_progress"));
    public static final StreamCodec<ByteBuf, ResearchProgressPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), ResearchProgressPayload::key,
            ResearchProgressPayload::new);

    @Override
    public Type<ResearchProgressPayload> type() {
        return TYPE;
    }
}
