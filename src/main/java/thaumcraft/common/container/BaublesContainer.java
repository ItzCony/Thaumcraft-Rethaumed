package thaumcraft.common.container;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.IBauble;

/** Port of BaublesContainer of Baubles 1.5.2: the seven slots of a player. All who see the player know what is in them. */
public class BaublesContainer extends SimpleContainer {
    public static final int SLOTS = 7;
    public static final MapCodec<BaublesContainer> CODEC = ItemStackWithSlot.CODEC.listOf().fieldOf("Items")
            .xmap(BaublesContainer::new, BaublesContainer::filledSlots);
    /** Fills the container that is there, open screens hold on to it. */
    public static final AttachmentSyncHandler<BaublesContainer> SYNC = new AttachmentSyncHandler<>() {
        @Override
        public void write(RegistryFriendlyByteBuf buf, BaublesContainer baubles, boolean initialSync) {
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, baubles.getItems());
        }

        @Override
        public BaublesContainer read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable BaublesContainer previous) {
            BaublesContainer baubles = previous == null ? new BaublesContainer() : previous;
            List<ItemStack> stacks = ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf);
            for (int slot = 0; slot < SLOTS; slot++) {
                baubles.setItem(slot, stacks.get(slot));
            }
            return baubles;
        }
    };

    private final ItemStack[] synced = new ItemStack[SLOTS];
    private boolean changed;

    public BaublesContainer() {
        super(SLOTS);
        Arrays.fill(this.synced, ItemStack.EMPTY);
    }

    private BaublesContainer(List<ItemStackWithSlot> filled) {
        this();
        filled.stream().filter(entry -> entry.isValidInContainer(SLOTS)).forEach(entry -> this.setItem(entry.slot(), entry.stack()));
    }

    private List<ItemStackWithSlot> filledSlots() {
        List<ItemStackWithSlot> filled = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!this.getItem(slot).isEmpty()) {
                filled.add(new ItemStackWithSlot(slot, this.getItem(slot)));
            }
        }
        return filled;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof IBauble bauble && bauble.getBaubleType(stack).hasSlot(slot);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        this.changed = true;
    }

    /** Whether the clients have to be told, asked once per tick. */
    public boolean pollChanged(Player player) {
        boolean poll = this.changed;
        this.changed = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.getItem(slot);
            poll |= stack.getItem() instanceof IBauble bauble && bauble.willAutoSync(stack, player) && !ItemStack.matches(stack, this.synced[slot]);
        }
        if (poll) {
            for (int slot = 0; slot < SLOTS; slot++) {
                this.synced[slot] = this.getItem(slot).copy();
            }
        }
        return poll;
    }
}
