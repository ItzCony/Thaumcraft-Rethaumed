package thaumcraft.common.lib.network;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerLogistics;

/** Server to client: how many of each item the golems can bring (1.12 PacketItemToClientContainer). */
public record LogisticsPayload(Map<ItemResource, Integer> offers) implements CustomPacketPayload {
    public static final Type<LogisticsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "logistics"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LogisticsPayload> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, ItemResource, Integer, Map<ItemResource, Integer>>map(HashMap::new, ItemResource.STREAM_CODEC, ByteBufCodecs.VAR_INT)
                    .map(LogisticsPayload::new, LogisticsPayload::offers);

    public void handle(Player player) {
        if (player.containerMenu instanceof ContainerLogistics menu) {
            menu.setOffers(this.offers);
        }
    }

    @Override
    public Type<LogisticsPayload> type() {
        return TYPE;
    }
}
