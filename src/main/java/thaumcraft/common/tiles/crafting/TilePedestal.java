package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.ticks.ContainerSingleItem;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TilePedestal: a single item, visible to the clients. */
public class TilePedestal extends TileThaumcraft implements ContainerSingleItem.BlockContainerSingleItem {
    private ItemStack item = ItemStack.EMPTY;

    public TilePedestal(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEDESTAL.get(), pos, state);
    }

    @Override
    public BlockEntity getContainerBlockEntity() {
        return this;
    }

    @Override
    public ItemStack getTheItem() {
        return this.item;
    }

    @Override
    public void setTheItem(ItemStack stack) {
        this.item = stack;
        this.sync();
    }

    @Override
    public ItemStack splitTheItem(int count) {
        ItemStack split = this.item.split(count);
        this.sync();
        return split;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return this.item.isEmpty();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("item", ItemStack.OPTIONAL_CODEC, this.item);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.item = input.read("item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    /** 11: an unstable infusion threw the item off, 12: the infusion is done. TODO(inlay): 5, a stabilizer held the item. */
    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != 11 && id != 12) {
            return super.triggerEvent(id, param);
        }
        if (this.level != null && this.level.isClientSide()) {
            if (id == 11) {
                FXDispatcher.INSTANCE.drawBamf(this.worldPosition.above(), 0.75F, 0.0F, 0.5F, true, true, null);
            } else {
                FXDispatcher.INSTANCE.drawBamf(this.worldPosition.above(), true, true, null);
            }
        }
        return true;
    }
}
