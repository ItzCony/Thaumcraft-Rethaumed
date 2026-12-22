package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Server to client: the aura around the player, for the Thaumometer (1.12 PacketAuraToClient). */
public record AuraPayload(int base, float vis, float flux) implements CustomPacketPayload {
    public static final Type<AuraPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aura"));
    public static final StreamCodec<ByteBuf, AuraPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AuraPayload::base,
            ByteBufCodecs.FLOAT, AuraPayload::vis,
            ByteBufCodecs.FLOAT, AuraPayload::flux,
            AuraPayload::new);

    @Override
    public Type<AuraPayload> type() {
        return TYPE;
    }
}
