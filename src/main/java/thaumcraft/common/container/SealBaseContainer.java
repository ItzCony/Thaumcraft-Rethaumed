package thaumcraft.common.container;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigFilter;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.lib.network.SealPayload;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 SealBaseContainer: the settings of a seal, one category at a time. */
public class SealBaseContainer extends AbstractContainerMenu {
    /** Up to 5 come the buttons of the categories, by their order. */
    public static final int BLACKLIST = 20;
    public static final int WHITELIST = 21;
    public static final int LOCK = 25;
    public static final int UNLOCK = 26;
    public static final int REDSTONE_ON = 27;
    public static final int REDSTONE_OFF = 28;
    public static final int TOGGLE_ON = 30;
    public static final int TOGGLE_OFF = 60;
    /** Less, and one more is more. */
    public static final int PRIORITY = 80;
    public static final int COLOR = 82;
    public static final int AREA_Y = 90;
    public static final int AREA_X = 92;
    public static final int AREA_Z = 94;
    private static final int MAX_PRIORITY = 5;
    private static final int MAX_AREA = 8;
    private static final int MIDDLE_X = 88;
    private static final int MIDDLE_Y = 72;

    public final SealEntity seal;
    public final int[] categories;
    public int category;
    private final Player player;

    public SealBaseContainer(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, SealHandler.receive(inventory.player.level(), SealPayload.STREAM_CODEC.decode(extra)));
    }

    public SealBaseContainer(int containerId, Inventory inventory, SealEntity seal) {
        super(ModMenus.SEAL.get(), containerId);
        this.seal = seal;
        this.player = inventory.player;
        this.categories = seal.getSeal() instanceof ISealGui gui ? gui.getGuiCategories() : new int[] {ISealGui.CAT_PRIORITY, ISealGui.CAT_TAGS};
        this.category = this.categories[0];
        if (seal.getSeal() instanceof ISealConfigFilter filter) {
            int last = filter.getFilterSize() - 1;
            for (int i = 0; i <= last; i++) {
                this.addSlot(new Ghost(filter, i, MIDDLE_X + i % 3 * 24 - last % 3 * 12 - 8, MIDDLE_Y + i / 3 * 24 - last / 3 * 12 - 8));
            }
        }
        this.addStandardInventorySlots(inventory, 8, 150);
    }

    public static void open(ServerPlayer player, SealEntity seal) {
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new SealBaseContainer(id, inventory, seal), Component.empty()),
                buffer -> SealPayload.STREAM_CODEC.encode(buffer, seal.payload(player.registryAccess())));
    }

    public boolean isOwner(Player player) {
        return this.seal.getOwner().equals(player.getStringUUID());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button >= 0 && button < this.categories.length) {
            this.category = this.categories[button];
            return true;
        }
        if (!this.set(player, button)) {
            return false;
        }
        this.settingsChanged();
        return true;
    }

    private void settingsChanged() {
        if (this.player.level() instanceof ServerLevel level) {
            SealHandler.changed(level, this.seal);
        }
    }

    private boolean set(Player player, int button) {
        if (this.category == ISealGui.CAT_TOGGLES && this.seal.getSeal() instanceof ISealConfigToggles config) {
            int toggles = config.getToggles().length;
            if (button >= TOGGLE_ON && button < TOGGLE_ON + toggles) {
                config.setToggle(button - TOGGLE_ON, true);
                return true;
            }
            if (button >= TOGGLE_OFF && button < TOGGLE_OFF + toggles) {
                config.setToggle(button - TOGGLE_OFF, false);
                return true;
            }
        }
        if (this.category == ISealGui.CAT_FILTER && this.seal.getSeal() instanceof ISealConfigFilter filter
                && (button == BLACKLIST || button == WHITELIST)) {
            filter.setBlacklist(button == BLACKLIST);
            return true;
        }
        int more = button % 2 == 0 ? -1 : 1;
        BlockPos area = this.seal.getArea();
        return switch (button) {
            // the owner only: 1.12 let anybody lock it and make it heed redstone, but not the other way round
            case LOCK, UNLOCK -> {
                boolean allowed = this.category == ISealGui.CAT_PRIORITY && this.isOwner(player);
                if (allowed) {
                    this.seal.setLocked(button == LOCK);
                }
                yield allowed;
            }
            case REDSTONE_ON, REDSTONE_OFF -> {
                boolean allowed = this.isOwner(player);
                if (allowed) {
                    this.seal.setRedstoneSensitive(button == REDSTONE_ON);
                }
                yield allowed;
            }
            case PRIORITY, PRIORITY + 1 -> {
                int priority = this.seal.getPriority() + more;
                boolean allowed = Math.abs(priority) <= MAX_PRIORITY;
                if (allowed) {
                    this.seal.setPriority((byte) priority);
                }
                yield allowed;
            }
            case COLOR, COLOR + 1 -> {
                int color = this.seal.getColor() + more;
                boolean allowed = color >= 0 && color <= 16;
                if (allowed) {
                    this.seal.setColor((byte) color);
                }
                yield allowed;
            }
            case AREA_Y, AREA_Y + 1 -> this.setArea(area.offset(0, more, 0));
            case AREA_X, AREA_X + 1 -> this.setArea(area.offset(more, 0, 0));
            case AREA_Z, AREA_Z + 1 -> this.setArea(area.offset(0, 0, more));
            default -> false;
        };
    }

    private boolean setArea(BlockPos area) {
        boolean allowed = this.seal.getSeal() instanceof ISealConfigArea && Math.min(area.getX(), Math.min(area.getY(), area.getZ())) >= 1
                && Math.max(area.getX(), Math.max(area.getY(), area.getZ())) <= MAX_AREA;
        if (allowed) {
            this.seal.setArea(area);
        }
        return allowed;
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP) {
            return; // 1.12 switched the number keys off
        }
        if (slotIndex >= 0 && this.slots.get(slotIndex) instanceof Ghost ghost) {
            if (ghost.isActive()) {
                // 1.12 took dragging with the left button for a click with the right one
                boolean right = (input == ContainerInput.QUICK_CRAFT ? getQuickcraftType(button) : button) == 1;
                ghost.click(right, input == ContainerInput.QUICK_MOVE, this.getCarried());
                this.settingsChanged();
            }
            return;
        }
        super.clicked(slotIndex, button, input, player);
    }

    /** No slot takes anything that way. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    /** 1.12 left the window open when the seal was gone. */
    @Override
    public boolean stillValid(Player player) {
        return SealHandler.getSealEntity(player.level(), this.seal.getSealPos()) == this.seal;
    }

    /** 1.12 SlotGhost: shows an entry of the filter, and what is put there stays with the player. */
    private class Ghost extends Slot {
        private final ISealConfigFilter filter;

        private Ghost(ISealConfigFilter filter, int index, int x, int y) {
            super(new SimpleContainer(filter.getFilterSize()), index, x, y);
            this.filter = filter;
        }

        private void click(boolean right, boolean shift, ItemStack carried) {
            int slot = this.getContainerSlot();
            int size = this.filter.getFilterSlotSize(slot);
            boolean same = this.hasItem() && ItemStack.isSameItemSameComponents(carried, this.getItem());
            if (!this.filter.hasStacksizeLimiters()) {
                if (right || !carried.isEmpty()) {
                    this.put(right ? ItemStack.EMPTY : carried, 0);
                }
            } else if (carried.isEmpty() ? this.hasItem() : right && same) {
                int amount = carried.isEmpty() ? shift ? 10 : 1 : carried.getCount();
                int left = right ? size - amount : size + amount;
                this.put(left < 0 ? ItemStack.EMPTY : this.getItem(), Math.max(0, left));
            } else if (!right && !carried.isEmpty()) {
                this.put(carried, same ? size + carried.getCount() : 0);
            }
        }

        private void put(ItemStack stack, int size) {
            this.set(stack.copyWithCount(1));
            this.filter.setFilterSlotSize(this.getContainerSlot(), size);
        }

        @Override
        public ItemStack getItem() {
            return this.filter.getFilterSlot(this.getContainerSlot());
        }

        @Override
        public void set(ItemStack stack) {
            this.filter.setFilterSlot(this.getContainerSlot(), stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isActive() {
            return SealBaseContainer.this.category == ISealGui.CAT_FILTER;
        }
    }
}
