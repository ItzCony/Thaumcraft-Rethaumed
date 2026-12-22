package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 PacketPlayerFlagToServer: the player jumped in the air, so the fall starts anew. */
public record PlayerFlagPayload(int flag) implements CustomPacketPayload {
    public static final Type<PlayerFlagPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "player_flag"));
    public static final StreamCodec<ByteBuf, PlayerFlagPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(PlayerFlagPayload::new, PlayerFlagPayload::flag);
    public static final int AIR_JUMP = 1;

    public void handle(Player player) {
        if (this.flag == AIR_JUMP && BaublesApi.isBaubleEquipped(player, ModItems.CLOUD_RING.get()) >= 0) {
            player.resetFallDistance();
        }
    }

    @Override
    public Type<PlayerFlagPayload> type() {
        return TYPE;
    }
}
