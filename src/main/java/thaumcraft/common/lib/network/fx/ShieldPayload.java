package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXShield: a runic shield was hit by the entity {@code target}, or from one of the sides below. */
public record ShieldPayload(int source, int target) implements CustomPacketPayload {
    public static final int ALL_AROUND = -1;
    public static final int FROM_BELOW = -2;
    public static final int FROM_ABOVE = -3;
    public static final Type<ShieldPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_shield"));
    public static final StreamCodec<ByteBuf, ShieldPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShieldPayload::source, ByteBufCodecs.VAR_INT, ShieldPayload::target, ShieldPayload::new);

    @Override
    public Type<ShieldPayload> type() {
        return TYPE;
    }
}
