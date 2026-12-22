package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Client to server: the player read the entry, so its "new" marks go away (1.12 PacketSyncResearchFlagsToServer). */
public record ResearchSeenPayload(String key) implements CustomPacketPayload {
    public static final Type<ResearchSeenPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research_seen"));
    public static final StreamCodec<ByteBuf, ResearchSeenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), ResearchSeenPayload::key,
            ResearchSeenPayload::new);

    @Override
    public Type<ResearchSeenPayload> type() {
        return TYPE;
    }
}
