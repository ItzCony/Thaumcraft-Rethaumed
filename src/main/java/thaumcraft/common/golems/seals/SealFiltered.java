package thaumcraft.common.golems.seals;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigFilter;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.lib.utils.InventoryUtils.InvFilter;
import thaumcraft.common.lib.utils.InventoryUtils.Match;

/** Port of 1.12.2 SealFiltered. */
public abstract class SealFiltered implements ISeal, ISealGui, ISealConfigFilter {
    /** What the seals that sort items ask, in the order of {@link #itemFilter()}; more may follow. */
    protected final SealToggle[] props;
    private final NonNullList<ItemStack> filter = NonNullList.withSize(this.getFilterSize(), ItemStack.EMPTY);
    private final int[] filterSize = new int[this.getFilterSize()];
    private boolean blacklist = true;

    protected SealFiltered(SealToggle... props) {
        this.props = props;
    }

    protected static SealToggle[] itemToggles(SealToggle... more) {
        SealToggle[] all = new SealToggle[4 + more.length];
        all[0] = new SealToggle(true, "pmeta", "golem.prop.meta");
        all[1] = new SealToggle(true, "pnbt", "golem.prop.nbt");
        all[2] = new SealToggle(false, "pore", "golem.prop.ore");
        all[3] = new SealToggle(false, "pmod", "golem.prop.mod");
        System.arraycopy(more, 0, all, 4, more.length);
        return all;
    }

    protected InvFilter itemFilter() {
        return new InvFilter(!this.props[0].value, !this.props[1].value, this.props[2].value, this.props[3].value);
    }

    /** The first of the stacks that the filter lets through. */
    protected Match findMatch(List<ItemStack> stacks) {
        return InventoryUtils.findFirstMatch(this.getInv(), this.filterSize, this.isBlacklist(), stacks, this.itemFilter());
    }

    /** What {@link ISealConfigToggles} asks for in those that have it. */
    public SealToggle[] getToggles() {
        return this.props;
    }

    protected static void playPickup(ServerLevel level, IGolemAPI golem, float pitch) {
        golem.getGolemEntity().playSound(SoundEvents.ITEM_PICKUP, 0.125F,
                ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * pitch);
    }

    @Override
    public void readCustomNBT(ValueInput input) {
        this.filter.clear();
        ContainerHelper.loadAllItems(input, this.filter);
        this.blacklist = input.getBooleanOr("bl", true);
        int[] sizes = input.getIntArray("Sizes").orElse(new int[0]);
        for (int i = 0; i < this.filterSize.length; i++) {
            this.filterSize[i] = i < sizes.length ? sizes[i] : 0;
        }
    }

    @Override
    public void writeCustomNBT(ValueOutput output) {
        ContainerHelper.saveAllItems(output, this.filter);
        output.putBoolean("bl", this.blacklist);
        output.putIntArray("Sizes", this.filterSize.clone());
    }

    @Override
    public int getFilterSize() {
        return 1;
    }

    @Override
    public NonNullList<ItemStack> getInv() {
        return this.filter;
    }

    @Override
    public ItemStack getFilterSlot(int slot) {
        return this.filter.get(slot);
    }

    @Override
    public int getFilterSlotSize(int slot) {
        return this.filterSize[slot];
    }

    @Override
    public void setFilterSlot(int slot, ItemStack stack) {
        this.filter.set(slot, stack.copy());
    }

    @Override
    public void setFilterSlotSize(int slot, int size) {
        this.filterSize[slot] = size;
    }

    @Override
    public boolean isBlacklist() {
        return this.blacklist;
    }

    @Override
    public void setBlacklist(boolean black) {
        this.blacklist = black;
    }

    @Override
    public boolean hasStacksizeLimiters() {
        return false;
    }
}
