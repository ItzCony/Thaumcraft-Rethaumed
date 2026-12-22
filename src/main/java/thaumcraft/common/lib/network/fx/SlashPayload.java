package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXSlash: a gust from one entity to another. */
public record SlashPayload(int source, int target) implements CustomPacketPayload {
    public static final Type<SlashPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_slash"));
    public static final StreamCodec<ByteBuf, SlashPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlashPayload::source, ByteBufCodecs.VAR_INT, SlashPayload::target, SlashPayload::new);

    @Override
    public Type<SlashPayload> type() {
        return TYPE;
    }
}
