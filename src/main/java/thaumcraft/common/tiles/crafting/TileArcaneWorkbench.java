package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.InventoryArcaneWorkbench;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 TileArcaneWorkbench: keeps the items on the table and pays vis from the chunk aura, or from the
 * 3x3 chunks around when a workbench charger sits on top. Not a Container itself, so hoppers ignore it as in 1.12.
 */
public class TileArcaneWorkbench extends BlockEntity implements MenuProvider {
    public final InventoryArcaneWorkbench inventoryCraft = new InventoryArcaneWorkbench(this::setChanged);

    public TileArcaneWorkbench(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_WORKBENCH.get(), pos, state);
    }

    private boolean hasCharger() {
        return this.level.getBlockState(this.worldPosition.above()).is(ModBlocks.ARCANE_WORKBENCH_CHARGER);
    }

    /** Vis available for crafting (server only). */
    public int getAura() {
        if (!this.hasCharger()) {
            return (int) AuraHandler.getVis(this.level, this.worldPosition);
        }
        int t = 0;
        for (int xx = -1; xx <= 1; xx++) {
            for (int zz = -1; zz <= 1; zz++) {
                t = (int) (t + AuraHandler.getVis(this.level, this.worldPosition.offset(xx * 16, 0, zz * 16)));
            }
        }
        return t;
    }

    public void spendAura(int vis) {
        if (!this.hasCharger()) {
            AuraHandler.drainVis(this.level, this.worldPosition, vis, false);
            return;
        }
        // 1.12: a ninth from every chunk, round after round until paid
        int q = vis;
        int z = Math.max(1, vis / 9);
        int attempts = 0;
        while (q > 0) {
            attempts++;
            for (int xx = -1; xx <= 1; xx++) {
                for (int zz = -1; zz <= 1; zz++) {
                    z = Math.min(z, q);
                    q = (int) (q - AuraHandler.drainVis(this.level, this.worldPosition.offset(xx * 16, 0, zz * 16), z, false));
                    if (q <= 0 || attempts > 1000) {
                        return;
                    }
                }
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerArcaneWorkbench(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            Containers.dropContents(this.level, pos, this.inventoryCraft);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.inventoryCraft.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.inventoryCraft.getItems().clear();
        ContainerHelper.loadAllItems(input, this.inventoryCraft.getItems());
    }
}
