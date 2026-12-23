package thaumcraft.common.container;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerResearchTable. Slot 0 holds the scribing tools, slot 1 the paper. */
public class ContainerResearchTable extends AbstractContainerMenu {
    /** Buttons: put the chosen card aside, draw two or three cards, choose one of them, finish or scrap the theory. */
    public static final int CARD_DONE = 1;
    public static final int DRAW_TWO = 2;
    public static final int DRAW_THREE = 3;
    public static final int FIRST_CARD = 4;
    public static final int COMPLETE = 7;
    public static final int SCRAP = 9;
    private static final Map<Integer, Long> ANTI_SPAM = new HashMap<>();

    public final TileResearchTable table;

    public ContainerResearchTable(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TileResearchTable) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    public ContainerResearchTable(int containerId, Inventory inventory, TileResearchTable table) {
        super(ModMenus.RESEARCH_TABLE.get(), containerId);
        this.table = table;
        this.addSlot(new TableSlot(table, 0, 16, 15));
        this.addSlot(new TableSlot(table, 1, 224, 16));
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(inventory, j + i * 9 + 9, 77 + j * 18, 190 + i * 18));
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                this.addSlot(new Slot(inventory, i + j * 3, 20 + i * 18, 190 + j * 18));
            }
        }
    }

    private static class TableSlot extends Slot {
        TableSlot(TileResearchTable table, int slot, int x, int y) {
            super(table, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }

    /** 1.12 enchantItem. */
    @Override
    public boolean clickMenuButton(Player p, int button) {
        ResearchTableData data = this.table.data;
        if (data == null || !(p instanceof ServerPlayer player)) {
            return false;
        }
        switch (button) {
            case CARD_DONE -> {
                if (data.lastDraw != null) {
                    data.savedCards.add(data.lastDraw.card.getSeed());
                }
                data.cardChoices.stream().filter(choice -> choice.selected).findFirst().ifPresent(choice -> data.lastDraw = choice);
                data.cardChoices.clear();
            }
            case FIRST_CARD, FIRST_CARD + 1, FIRST_CARD + 2 -> {
                if (!this.chooseCard(player, data, button - FIRST_CARD)) {
                    return false;
                }
            }
            case COMPLETE -> {
                if (!data.isComplete()) {
                    return false;
                }
                this.table.finishTheory(player);
            }
            case SCRAP -> {
                if (data.isComplete()) {
                    return false;
                }
                this.table.data = null;
            }
            case DRAW_TWO, DRAW_THREE -> {
                if (!data.isComplete() && this.table.consumePaperFromTable()) {
                    data.drawCards(button, player);
                }
            }
            default -> {
                return false;
            }
        }
        this.table.sync();
        return true;
    }

    private boolean chooseCard(ServerPlayer player, ResearchTableData data, int index) {
        long now = System.currentTimeMillis();
        if (now - ANTI_SPAM.getOrDefault(player.getId(), 0L) < 333L) {
            return false;
        }
        ANTI_SPAM.put(player.getId(), now);
        // 1.12 left it to the client not to choose twice
        if (index >= data.cardChoices.size() || data.cardChoices.stream().anyMatch(choice -> choice.selected)) {
            return false;
        }

        TheorycraftCard card = data.cardChoices.get(index).card;
        ItemStack[] items = card.getRequiredItems();
        if (items != null) {
            for (ItemStack stack : items) {
                if (stack != null && !stack.isEmpty() && !InventoryUtils.isPlayerCarryingAmount(player, stack, true)) {
                    return false;
                }
            }
            boolean[] consumed = card.getRequiredItemsConsumed();
            if (consumed != null && consumed.length == items.length) {
                for (int a = 0; a < items.length; a++) {
                    if (consumed[a] && items[a] != null && !items[a].isEmpty()) {
                        InventoryUtils.consumePlayerItem(player, items[a], true);
                    }
                }
            }
        }

        if (!card.activate(player, data)) {
            return false;
        }
        this.table.consumeInkFromTable();
        data.cardChoices.get(index).selected = true;
        data.addInspiration(-card.getInspirationCost());
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();
        // 1.12 only moved things out of the table that way, never into it
        if (index < 2 ? !this.moveItemStackTo(stack, 2, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, 2, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return clicked;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.table.stillValid(player);
    }
}
