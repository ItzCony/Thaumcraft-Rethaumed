package thaumcraft.common.lib.network;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.AspectList;

/** Server -> client: the resolved item aspect table (recipes, and therefore generated aspects, only exist on the server). */
public record SyncAspectsPayload(Map<Item, AspectList> tags) implements CustomPacketPayload {
    public static final Type<SyncAspectsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "sync_aspects"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAspectsPayload> STREAM_CODEC = ByteBufCodecs
            .<RegistryFriendlyByteBuf, Item, AspectList, Map<Item, AspectList>>map(HashMap::new, ByteBufCodecs.registry(Registries.ITEM), AspectList.STREAM_CODEC)
            .map(SyncAspectsPayload::new, SyncAspectsPayload::tags);

    @Override
    public Type<SyncAspectsPayload> type() {
        return TYPE;
    }
}
