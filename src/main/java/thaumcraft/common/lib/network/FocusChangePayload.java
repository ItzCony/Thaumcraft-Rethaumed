package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;

/** Port of 1.12.2 PacketFocusChangeToServer. */
public record FocusChangePayload(String focus) implements CustomPacketPayload {
    public static final Type<FocusChangePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "focus_change"));
    public static final StreamCodec<ByteBuf, FocusChangePayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(FocusChangePayload::new, FocusChangePayload::focus);

    void handle(Player player) {
        if (player.getMainHandItem().getItem() instanceof ICaster) {
            CasterManager.changeFocus(player.getMainHandItem(), player, this.focus);
        } else if (player.getOffhandItem().getItem() instanceof ICaster) {
            CasterManager.changeFocus(player.getOffhandItem(), player, this.focus);
        }
    }

    @Override
    public Type<FocusChangePayload> type() {
        return TYPE;
    }
}
