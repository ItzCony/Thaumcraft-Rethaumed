package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.common.tiles.devices.TilePotionSprayer;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerPotionSprayer. */
public class ContainerPotionSprayer extends ContainerSingleSlot<TilePotionSprayer> {
    public ContainerPotionSprayer(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TilePotionSprayer) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    public ContainerPotionSprayer(int containerId, Inventory inventory, TilePotionSprayer sprayer) {
        super(ModMenus.POTION_SPRAYER.get(), containerId, inventory, sprayer, 56, 64, 16, 151);
    }
}
