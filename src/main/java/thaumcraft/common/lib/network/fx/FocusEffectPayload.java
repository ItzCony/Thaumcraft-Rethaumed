package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXFocusEffect: these focus effects leave from here. */
public record FocusEffectPayload(Vec3 at, Vec3 motion, List<String> effects) implements CustomPacketPayload {
    public static final Type<FocusEffectPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_focus_effect"));
    public static final StreamCodec<ByteBuf, FocusEffectPayload> STREAM_CODEC = StreamCodec.composite(
            Vec3.STREAM_CODEC, FocusEffectPayload::at,
            Vec3.STREAM_CODEC, FocusEffectPayload::motion,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), FocusEffectPayload::effects, FocusEffectPayload::new);

    @Override
    public Type<FocusEffectPayload> type() {
        return TYPE;
    }
}
