package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXInfusionSource: the matrix takes apart the item on a pedestal, or, if both are the matrix, the levels of an entity. */
public record InfusionSourcePayload(BlockPos matrix, BlockPos source, int entity) implements CustomPacketPayload {
    public static final Type<InfusionSourcePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_infusion_source"));
    public static final StreamCodec<ByteBuf, InfusionSourcePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InfusionSourcePayload::matrix, BlockPos.STREAM_CODEC, InfusionSourcePayload::source,
            ByteBufCodecs.VAR_INT, InfusionSourcePayload::entity, InfusionSourcePayload::new);

    @Override
    public Type<InfusionSourcePayload> type() {
        return TYPE;
    }
}
