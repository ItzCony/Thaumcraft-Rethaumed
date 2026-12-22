package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXZap: a lightning bolt from here to there. */
public record ZapPayload(Vec3 source, Vec3 target, int color, float width) implements CustomPacketPayload {
    public static final Type<ZapPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_zap"));
    public static final StreamCodec<ByteBuf, ZapPayload> STREAM_CODEC = StreamCodec.composite(
            Vec3.STREAM_CODEC, ZapPayload::source,
            Vec3.STREAM_CODEC, ZapPayload::target,
            ByteBufCodecs.INT, ZapPayload::color,
            ByteBufCodecs.FLOAT, ZapPayload::width, ZapPayload::new);

    @Override
    public Type<ZapPayload> type() {
        return TYPE;
    }
}
