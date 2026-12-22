package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerPlayerExpanded;

/** Port of PacketOpenBaublesInventory and PacketOpenNormalInventory of Baubles 1.5.2: from one inventory to the other. */
public record BaublesInventoryPayload(boolean open) implements CustomPacketPayload {
    public static final Type<BaublesInventoryPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "baubles_inventory"));
    public static final StreamCodec<ByteBuf, BaublesInventoryPayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(BaublesInventoryPayload::new, BaublesInventoryPayload::open);

    public void handle(ServerPlayer player) {
        if (this.open) {
            player.containerMenu.removed(player); // openMenu leaves what lies in the vanilla inventory where it is
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerPlayerExpanded(id, inventory), Component.translatable("container.crafting")));
        } else {
            player.doCloseContainer();
        }
    }

    @Override
    public Type<BaublesInventoryPayload> type() {
        return TYPE;
    }
}
