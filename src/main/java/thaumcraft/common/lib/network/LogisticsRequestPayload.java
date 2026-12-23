package thaumcraft.common.lib.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerLogistics;

/** Port of 1.12.2 PacketLogisticsRequestToServer. The place to bring it to is that of the open window. */
public record LogisticsRequestPayload(ItemResource item, int amount) implements CustomPacketPayload {
    public static final Type<LogisticsRequestPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "logistics_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LogisticsRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ItemResource.STREAM_CODEC, LogisticsRequestPayload::item,
            ByteBufCodecs.VAR_INT, LogisticsRequestPayload::amount,
            LogisticsRequestPayload::new);

    void handle(Player player) {
        if (player.containerMenu instanceof ContainerLogistics menu) {
            menu.order((ServerPlayer) player, this.item, this.amount);
        }
    }

    @Override
    public Type<LogisticsRequestPayload> type() {
        return TYPE;
    }
}
