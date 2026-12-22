package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXFocusPartImpact: these focus effects hit here. */
public record FocusImpactPayload(Vec3 at, List<String> effects) implements CustomPacketPayload {
    public static final Type<FocusImpactPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_focus_impact"));
    public static final StreamCodec<ByteBuf, FocusImpactPayload> STREAM_CODEC = StreamCodec.composite(
            Vec3.STREAM_CODEC, FocusImpactPayload::at,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), FocusImpactPayload::effects, FocusImpactPayload::new);

    @Override
    public Type<FocusImpactPayload> type() {
        return TYPE;
    }
}
