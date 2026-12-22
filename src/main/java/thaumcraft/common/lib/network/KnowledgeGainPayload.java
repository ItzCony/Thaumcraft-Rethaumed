package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;

/** Server to client: one full point of knowledge was gained (1.12 PacketKnowledgeGain). */
public record KnowledgeGainPayload(KnowledgeType knowledge, String category) implements CustomPacketPayload {
    public static final Type<KnowledgeGainPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "knowledge_gain"));
    public static final StreamCodec<ByteBuf, KnowledgeGainPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> KnowledgeType.values()[i], KnowledgeType::ordinal), KnowledgeGainPayload::knowledge,
            ByteBufCodecs.STRING_UTF8, KnowledgeGainPayload::category,
            KnowledgeGainPayload::new);

    @Override
    public Type<KnowledgeGainPayload> type() {
        return TYPE;
    }
}
