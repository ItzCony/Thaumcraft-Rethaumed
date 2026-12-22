package thaumcraft.common.lib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.Recipe;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerThaumatorium;

/** Port of 1.12.2 PacketSelectThaumotoriumRecipeToServer: a click on a recipe of the open thaumatorium. */
public record SelectThaumatoriumRecipePayload(ResourceKey<Recipe<?>> recipe) implements CustomPacketPayload {
    public static final Type<SelectThaumatoriumRecipePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "select_thaumatorium_recipe"));
    public static final StreamCodec<ByteBuf, SelectThaumatoriumRecipePayload> STREAM_CODEC =
            ResourceKey.streamCodec(Registries.RECIPE).map(SelectThaumatoriumRecipePayload::new, SelectThaumatoriumRecipePayload::recipe);

    /** 1.12 took any position; here only the thaumatorium the player has open. */
    void handle(Player player) {
        if (player.containerMenu instanceof ContainerThaumatorium menu && menu.stillValid(player)) {
            menu.thaumatorium.toggleOrder(this.recipe, player);
        }
    }

    @Override
    public Type<SelectThaumatoriumRecipePayload> type() {
        return TYPE;
    }
}
