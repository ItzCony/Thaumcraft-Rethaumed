package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import thaumcraft.common.tiles.devices.TileSpa;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerSpa. */
public class ContainerSpa extends ContainerSingleSlot<TileSpa> {
    public static final int BUTTON_MIX = 1;

    public ContainerSpa(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TileSpa) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    public ContainerSpa(int containerId, Inventory inventory, TileSpa spa) {
        super(ModMenus.SPA.get(), containerId, inventory, spa, 65, 31, 8, 84);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BUTTON_MIX) {
            return false;
        }
        this.tile.toggleMix();
        return true;
    }
}
