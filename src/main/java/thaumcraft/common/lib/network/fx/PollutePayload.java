package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXPollute: flux rises from a block. */
public record PollutePayload(BlockPos pos, byte amount) implements CustomPacketPayload {
    public static final Type<PollutePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_pollute"));
    public static final StreamCodec<ByteBuf, PollutePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PollutePayload::pos, ByteBufCodecs.BYTE, PollutePayload::amount, PollutePayload::new);

    public PollutePayload(BlockPos pos, float amount) {
        this(pos, (byte) Math.max(1.0F, amount));
    }

    @Override
    public Type<PollutePayload> type() {
        return TYPE;
    }
}
