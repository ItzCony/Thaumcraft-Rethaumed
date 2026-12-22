package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.tiles.crafting.FocusTree;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;

/** Port of 1.12.2 PacketFocusNodesToServer: the plan of the open focal manipulator was changed. */
public record FocusNodesPayload(List<CompoundTag> nodes, String name) implements CustomPacketPayload {
    public static final Type<FocusNodesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "focus_nodes"));
    public static final StreamCodec<ByteBuf, FocusNodesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG.apply(ByteBufCodecs.list(FocusTree.MAX_NODES)), FocusNodesPayload::nodes,
            ByteBufCodecs.STRING_UTF8, FocusNodesPayload::name, FocusNodesPayload::new);

    /** 1.12 took any position, and changes to a focus that was being made and paid for. */
    void handle(Player player) {
        if (player.containerMenu instanceof ContainerFocalManipulator menu && menu.stillValid(player) && menu.table.vis <= 0.0F) {
            menu.table.tree.deserialize(this.nodes);
            FocusNamePayload.rename(menu.table, this.name);
        }
    }

    public static FocusNodesPayload of(TileFocalManipulator table) {
        return new FocusNodesPayload(table.tree.serialize(), table.focusName);
    }

    @Override
    public Type<FocusNodesPayload> type() {
        return TYPE;
    }
}
