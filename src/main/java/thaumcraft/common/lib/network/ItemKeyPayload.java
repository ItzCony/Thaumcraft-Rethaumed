package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.items.tools.ItemElementalShovel;

/**
 * Port of 1.12.2 PacketItemKeyToServer: the player pressed a key of what is in the hand.
 *
 * @param mod 1 with ctrl, 2 with shift, else 0
 */
public record ItemKeyPayload(int key, int mod) implements CustomPacketPayload {
    public static final int MISC_TOGGLE = 1;

    public static final Type<ItemKeyPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "item_key"));
    public static final StreamCodec<ByteBuf, ItemKeyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ItemKeyPayload::key, ByteBufCodecs.VAR_INT, ItemKeyPayload::mod, ItemKeyPayload::new);

    void handle(Player player) {
        if (this.key != MISC_TOGGLE) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof ICaster) {
            CasterManager.toggleMisc(stack, this.mod);
        } else if (player.getOffhandItem().getItem() instanceof ICaster) {
            CasterManager.toggleMisc(player.getOffhandItem(), this.mod);
        }
        if (stack.getItem() instanceof ItemElementalShovel) {
            ItemElementalShovel.setOrientation(stack, ItemElementalShovel.getOrientation(stack) + 1);
        }
    }

    @Override
    public Type<ItemKeyPayload> type() {
        return TYPE;
    }
}
