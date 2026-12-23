package thaumcraft.common.container;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.common.golems.seals.SealProvide;
import thaumcraft.common.lib.network.LogisticsPayload;
import thaumcraft.init.ModMenus;

/**
 * Port of 1.12.2 ContainerLogistics: what the provider seals of the player within 32 blocks have to give. The window gets
 * all of it, and searches, sorts and scrolls on its own; 1.12 searched by the names in the language of the server.
 */
public class ContainerLogistics extends AbstractContainerMenu {
    public static final int COLUMNS = 9;
    public static final int ROWS = 9;
    private static final int RANGE = 32;
    /** Tells one order from another of the same things, see {@link GolemHelper#requestProvisioning}. */
    private static int orders;

    private final Player player;
    /** Where to bring it, null to the player. */
    private final @Nullable SealPos target;
    private @Nullable Map<ItemResource, Integer> offers;

    public ContainerLogistics(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public ContainerLogistics(int containerId, Inventory inventory, @Nullable SealPos target) {
        super(ModMenus.LOGISTICS.get(), containerId);
        this.player = inventory.player;
        this.target = target;
        // only pictures, which the window puts there; the server knows of none
        SimpleContainer shown = new SimpleContainer(COLUMNS * ROWS) {
            @Override
            public int getMaxStackSize(ItemStack stack) {
                return Integer.MAX_VALUE;
            }
        };
        for (int i = 0; i < shown.getContainerSize(); i++) {
            this.addSlot(new Slot(shown, i, 19 + i % COLUMNS * 19, 19 + i / COLUMNS * 19));
        }
    }

    public static void open(ServerPlayer player, @Nullable SealPos target) {
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new ContainerLogistics(id, inventory, target), Component.empty()));
    }

    public Map<ItemResource, Integer> getOffers() {
        return this.offers == null ? Map.of() : this.offers;
    }

    public void setOffers(Map<ItemResource, Integer> offers) {
        this.offers = offers;
    }

    public static Map<ItemResource, Integer> findOffers(ServerLevel level, Player player) {
        Map<BlockPos, Map<ItemResource, Integer>> inventories = new HashMap<>();
        for (SealEntity seal : SealHandler.getSealsInRange(level, player.blockPosition(), RANGE)) {
            if (seal.getSeal() instanceof SealProvide provider && seal.getOwner().equals(player.getStringUUID())) {
                // 1.12 counted what is in a chest once for each of its seals
                Map<ItemResource, Integer> inventory = inventories.computeIfAbsent(inventoryAt(level, seal.getSealPos().pos()), pos -> new HashMap<>());
                provider.getOffers(level, seal.getSealPos()).forEach((item, count) -> inventory.merge(item, count, Math::max));
            }
        }
        Map<ItemResource, Integer> offers = new HashMap<>();
        inventories.values().forEach(inventory -> inventory.forEach((item, count) -> offers.merge(item, count, Integer::sum)));
        return offers;
    }

    /** The same block for both halves of a double chest. */
    private static BlockPos inventoryAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) == ChestType.RIGHT ? ChestBlock.getConnectedBlockPos(pos, state) : pos;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.player instanceof ServerPlayer user && (this.offers == null || user.tickCount % 20 == 0)) {
            Map<ItemResource, Integer> found = findOffers(user.level(), user);
            if (!found.equals(this.offers)) {
                this.offers = found;
                PacketDistributor.sendToPlayer(user, new LogisticsPayload(found));
            }
        }
    }

    /** Asks the golems for it, a stack at a time, but not for more than there is. */
    public void order(ServerPlayer user, ItemResource item, int amount) {
        int left = Math.min(amount, findOffers(user.level(), user).getOrDefault(item, 0));
        while (left > 0) {
            ItemStack stack = item.toStack(Math.min(left, item.getMaxStackSize()));
            left -= stack.getCount();
            if (this.target == null) {
                GolemHelper.requestProvisioning(user.level(), user, stack, ++orders);
            } else {
                GolemHelper.requestProvisioning(user.level(), this.target.pos(), this.target.face(), stack, ++orders);
            }
        }
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {}

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
