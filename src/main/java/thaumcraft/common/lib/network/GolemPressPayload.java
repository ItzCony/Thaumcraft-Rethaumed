package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerGolemBuilder;

/**
 * The message of the 1.12.2 GuiGolemBuilder to its tile: a golem was chosen in the open press.
 *
 * @param start whether to build it, or only to look for its components
 */
public record GolemPressPayload(long golem, boolean start) implements CustomPacketPayload {
    public static final Type<GolemPressPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "golem_press"));
    public static final StreamCodec<ByteBuf, GolemPressPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.LONG, GolemPressPayload::golem, ByteBufCodecs.BOOL, GolemPressPayload::start, GolemPressPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof ContainerGolemBuilder menu && menu.stillValid(player)) {
            menu.order(player, this.golem, this.start);
        }
    }

    @Override
    public Type<GolemPressPayload> type() {
        return TYPE;
    }
}
