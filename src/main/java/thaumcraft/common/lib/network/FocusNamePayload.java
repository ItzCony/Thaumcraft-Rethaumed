package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;

/** Port of 1.12.2 PacketFocusNameToServer: the name for the focus in the open focal manipulator. */
public record FocusNamePayload(String name) implements CustomPacketPayload {
    public static final Type<FocusNamePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "focus_name"));
    public static final StreamCodec<ByteBuf, FocusNamePayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(FocusNamePayload::new, FocusNamePayload::name);

    void handle(Player player) {
        if (player.containerMenu instanceof ContainerFocalManipulator menu && menu.stillValid(player)) {
            rename(menu.table, this.name);
        }
    }

    static void rename(TileFocalManipulator table, String name) {
        String clean = StringUtil.filterText(name);
        if (clean.length() <= TileFocalManipulator.MAX_NAME) {
            table.focusName = clean;
        }
        table.setChanged();
    }

    @Override
    public Type<FocusNamePayload> type() {
        return TYPE;
    }
}
