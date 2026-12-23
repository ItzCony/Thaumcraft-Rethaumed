package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.seals.SealPos;

/** Server to client: a seal with its settings, or that it is gone (1.12 PacketSealToClient and PacketSealFilterToClient). */
public record SealPayload(SealPos pos, Optional<CompoundTag> data) implements CustomPacketPayload {
    public static final Type<SealPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "seal"));
    public static final StreamCodec<ByteBuf, SealPayload> STREAM_CODEC = StreamCodec.composite(
            SealPos.STREAM_CODEC, SealPayload::pos,
            ByteBufCodecs.OPTIONAL_COMPOUND_TAG, SealPayload::data,
            SealPayload::new);

    @Override
    public Type<SealPayload> type() {
        return TYPE;
    }
}
