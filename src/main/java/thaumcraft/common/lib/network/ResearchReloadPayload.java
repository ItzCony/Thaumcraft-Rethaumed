package thaumcraft.common.lib.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.api.research.ResearchEntry;

/** Server to client: all the research, after {@code /thaumcraft reload}. */
public record ResearchReloadPayload(List<ResearchEntry> entries) implements CustomPacketPayload {
    public static final Type<ResearchReloadPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research_reload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchReloadPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistriesTrusted(ResearchEntry.CODEC.listOf()).map(ResearchReloadPayload::new, ResearchReloadPayload::entries);

    @Override
    public Type<ResearchReloadPayload> type() {
        return TYPE;
    }
}
