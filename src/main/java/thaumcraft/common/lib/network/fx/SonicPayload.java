package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXSonic: the scream of what is under an eldritch hood. */
public record SonicPayload(int source) implements CustomPacketPayload {
    public static final Type<SonicPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_sonic"));
    public static final StreamCodec<ByteBuf, SonicPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(SonicPayload::new, SonicPayload::source);

    @Override
    public Type<SonicPayload> type() {
        return TYPE;
    }
}
