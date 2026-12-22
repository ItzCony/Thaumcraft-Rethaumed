package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Server to client: shows the toast (1.12 sent the POPUP research flag). */
public record ResearchCompletePayload(String key) implements CustomPacketPayload {
    public static final Type<ResearchCompletePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research_complete"));
    public static final StreamCodec<ByteBuf, ResearchCompletePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ResearchCompletePayload::key,
            ResearchCompletePayload::new);

    @Override
    public Type<ResearchCompletePayload> type() {
        return TYPE;
    }
}
