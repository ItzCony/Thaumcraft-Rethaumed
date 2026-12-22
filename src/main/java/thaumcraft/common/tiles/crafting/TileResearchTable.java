package thaumcraft.common.tiles.crafting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftManager;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileResearchTable: scribing tools, paper and the theory in progress. */
public class TileResearchTable extends TileThaumcraft implements Container, MenuProvider {
    private static final double AID_RANGE = 5.0;

    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    public @Nullable ResearchTableData data;

    public TileResearchTable(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_TABLE.get(), pos, state);
    }

    // ------------------------------------------------------------------ theories

    public void startNewTheory(Player player, Set<String> aids) {
        this.data = new ResearchTableData(player, this);
        this.data.initialize(player, aids);
        this.sync();
    }

    /** Turns the progress into theories. The categories after the first few only count for two thirds. */
    public void finishTheory(ServerPlayer player) {
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(this.data.categoryTotals.entrySet());
        sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        int i = 0;
        for (Map.Entry<String, Integer> total : sorted) {
            int tot = Math.round(total.getValue() / 100.0F * KnowledgeType.THEORY.progression);
            if (i > this.data.penaltyStart) {
                tot = (int) Math.max(1.0, tot * 0.666666667);
            }
            ResearchManager.addKnowledge(player, KnowledgeType.THEORY, total.getKey(), tot);
            i++;
        }
        this.data = null;
    }

    /** The keys of all aids in reach. */
    public Set<String> checkSurroundingAids() {
        Set<String> found = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(this.worldPosition.offset(-4, -1, -4), this.worldPosition.offset(4, 1, 4))) {
            BlockState state = this.level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            for (Map.Entry<String, ITheorycraftAid> aid : TheorycraftManager.aids.entrySet()) {
                Object object = aid.getValue().getAidObject();
                if (state.getBlock() == object
                        || object instanceof ItemStack stack && stack.is(state.getCloneItemStack(this.level, pos, false).getItem())) {
                    found.add(aid.getKey());
                }
            }
        }

        AABB area = AABB.ofSize(this.worldPosition.getCenter(), 2.0 * AID_RANGE, 2.0 * AID_RANGE, 2.0 * AID_RANGE);
        for (Entity entity : this.level.getEntities((Entity) null, area)) {
            for (Map.Entry<String, ITheorycraftAid> aid : TheorycraftManager.aids.entrySet()) {
                if (aid.getValue().getAidObject() instanceof Class<?> type && type.isInstance(entity)) {
                    found.add(aid.getKey());
                }
            }
        }
        return found;
    }

    public boolean consumeInkFromTable() {
        ItemStack tools = this.items.get(0);
        if (tools.getItem() instanceof IScribeTools && tools.getDamageValue() < tools.getMaxDamage()) {
            tools.setDamageValue(tools.getDamageValue() + 1);
            this.sync();
            return true;
        }
        return false;
    }

    public boolean consumePaperFromTable() {
        if (this.items.get(1).is(Items.PAPER)) {
            this.removeItem(1, 1);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ inventory

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        stack.limitSize(this.getMaxStackSize(stack));
        this.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 ? stack.getItem() instanceof IScribeTools : slot == 1 && stack.is(Items.PAPER);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.setChanged();
    }

    /** The clients draw the tools and count the paper. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ menu, data

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerResearchTable(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        if (this.data != null) {
            this.data.serialize(output.child("note"));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, this.items);
        this.data = input.child("note").map(note -> {
            ResearchTableData loaded = new ResearchTableData(this);
            loaded.deserialize(note);
            return loaded;
        }).orElse(null);
    }
}
