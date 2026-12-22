package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import thaumcraft.Thaumcraft;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.common.container.ContainerResearchTable;

/** Client to server: start a theory at the open research table with these aids (1.12 PacketStartTheoryToServer). */
public record StartTheoryPayload(List<String> aids) implements CustomPacketPayload {
    public static final Type<StartTheoryPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "start_theory"));
    public static final StreamCodec<ByteBuf, StartTheoryPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(64)), StartTheoryPayload::aids,
            StartTheoryPayload::new);

    /** 1.12 believed whatever the client sent; the GUI allows nothing that this refuses. */
    void handle(Player player) {
        if (player.containerMenu instanceof ContainerResearchTable menu && menu.stillValid(player) && menu.table.data == null) {
            Set<String> wanted = new HashSet<>(this.aids);
            wanted.retainAll(menu.table.checkSurroundingAids());
            if (wanted.isEmpty() || wanted.size() < ResearchTableData.getAvailableInspiration(player)) {
                menu.table.startNewTheory(player, wanted);
            }
        }
    }

    @Override
    public Type<StartTheoryPayload> type() {
        return TYPE;
    }
}
