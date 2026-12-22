package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.common.items.tools.ItemElementalShovel;

/**
 * Port of 1.12.2 PacketItemKeyToServer: the player pressed a key of what is in the hand. TODO(casters): the gauntlet
 * listens too, and wants to know of ctrl and shift.
 */
public record ItemKeyPayload(int key) implements CustomPacketPayload {
    public static final int MISC_TOGGLE = 1;

    public static final Type<ItemKeyPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "item_key"));
    public static final StreamCodec<ByteBuf, ItemKeyPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(ItemKeyPayload::new, ItemKeyPayload::key);

    void handle(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (this.key == MISC_TOGGLE && stack.getItem() instanceof ItemElementalShovel) {
            ItemElementalShovel.setOrientation(stack, ItemElementalShovel.getOrientation(stack) + 1);
        }
    }

    @Override
    public Type<ItemKeyPayload> type() {
        return TYPE;
    }
}
