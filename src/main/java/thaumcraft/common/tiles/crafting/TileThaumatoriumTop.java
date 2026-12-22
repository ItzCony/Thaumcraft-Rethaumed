package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ticks.ContainerSingleItem;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileThaumatoriumTop: hands everything down to the lower half. */
public class TileThaumatoriumTop extends TileThaumcraft implements IAspectContainer, IEssentiaTransport, ContainerSingleItem.BlockContainerSingleItem {
    public TileThaumatoriumTop(BlockPos pos, BlockState state) {
        super(ModBlockEntities.THAUMATORIUM_TOP.get(), pos, state);
    }

    private @Nullable TileThaumatorium base() {
        return this.level != null && this.level.getBlockEntity(this.worldPosition.below()) instanceof TileThaumatorium base ? base : null;
    }

    // ------------------------------------------------------------------ item

    @Override
    public BlockEntity getContainerBlockEntity() {
        return this;
    }

    @Override
    public ItemStack getTheItem() {
        TileThaumatorium base = this.base();
        return base == null ? ItemStack.EMPTY : base.getTheItem();
    }

    @Override
    public ItemStack splitTheItem(int count) {
        TileThaumatorium base = this.base();
        return base == null ? ItemStack.EMPTY : base.splitTheItem(count);
    }

    @Override
    public void setTheItem(ItemStack stack) {
        TileThaumatorium base = this.base();
        if (base != null) {
            base.setTheItem(stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return this.base() != null;
    }

    @Override
    public boolean stillValid(Player player) {
        TileThaumatorium base = this.base();
        return base != null && base.stillValid(player);
    }

    // ------------------------------------------------------------------ essentia

    @Override
    public AspectList getAspects() {
        TileThaumatorium base = this.base();
        return base == null ? new AspectList() : base.getAspects();
    }

    @Override
    public void setAspects(AspectList aspects) {
        TileThaumatorium base = this.base();
        if (base != null) {
            base.setAspects(aspects);
        }
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        TileThaumatorium base = this.base();
        return base == null ? amount : base.addToContainer(tag, amount);
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        TileThaumatorium base = this.base();
        return base != null && base.takeFromContainer(tag, amount);
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        TileThaumatorium base = this.base();
        return base != null && base.doesContainerContainAmount(tag, amount);
    }

    @Override
    public int containerContains(Aspect tag) {
        TileThaumatorium base = this.base();
        return base == null ? 0 : base.containerContains(tag);
    }

    @Override
    public boolean isConnectable(Direction face) {
        TileThaumatorium base = this.base();
        return base != null && base.isConnectable(face);
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return this.isConnectable(face);
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
        TileThaumatorium base = this.base();
        if (base != null) {
            base.setSuction(aspect, amount);
        }
    }

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        TileThaumatorium base = this.base();
        return base == null ? null : base.getSuctionType(face);
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        TileThaumatorium base = this.base();
        return base == null ? 0 : base.getSuctionAmount(face);
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        TileThaumatorium base = this.base();
        return base == null ? 0 : base.addEssentia(aspect, amount, face);
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }
}
