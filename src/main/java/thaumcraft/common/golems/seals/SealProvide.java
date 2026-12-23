package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.ProvisionRequest;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.lib.utils.InventoryUtils.InvFilter;

/** Port of 1.12.2 SealProvide: gives out of the block what others within 64 blocks ask for, see {@link GolemHelper#requestProvisioning}. */
public class SealProvide extends SealFiltered implements ISealConfigToggles {
    private static final int FETCH = 0;
    private static final int TO_ENTITY = 1;
    private static final int TO_BLOCK = 2;

    private int delay = new Random().nextInt(88);

    public SealProvide() {
        super(itemToggles(new SealToggle(false, "psing", "golem.prop.single"), new SealToggle(false, "pleave", "golem.prop.leave")));
    }

    @Override
    public String getKey() {
        return "thaumcraft:provider";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    /** 1.12 took items of any damage only when the request had the damage 32767, and then handed out one with that damage. */
    private static InvFilter requested(ProvisionRequest request) {
        return request.isAnyDamage() ? new InvFilter(true, false, false, false) : InvFilter.STRICT;
    }

    private static @Nullable BlockPos target(ProvisionRequest request) {
        return request.getSeal() != null ? request.getSeal().getSealPos().pos()
                : request.getEntity() != null ? request.getEntity().blockPosition() : request.getPos();
    }

    /** How many of each item there are to give. */
    public Map<ItemResource, Integer> getOffers(ServerLevel level, SealPos pos) {
        Map<ItemResource, Integer> offers = new HashMap<>();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        for (int slot = 0; inventory != null && slot < inventory.size(); slot++) {
            ItemResource item = inventory.getResource(slot);
            if (!item.isEmpty() && !this.findMatch(List.of(item.toStack())).stack().isEmpty()) {
                offers.merge(item, inventory.getAmountAsInt(slot), Integer::sum);
            }
        }
        if (this.props[5].value) { // 1.12 offered the last one too, and then never gave it
            offers.replaceAll((item, count) -> count - 1);
            offers.values().removeIf(count -> count == 0);
        }
        return offers;
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        List<ProvisionRequest> requests = GolemHelper.getProvisionRequests(level);
        if (this.delay % 100 == 0) {
            // 1.12 also forgot those that nobody had taken up yet, or that a golem gave up
            requests.removeIf(request -> request.isInvalid() || request.getTimeout() < System.currentTimeMillis());
        }
        if (this.delay++ % 20 != 0) {
            return;
        }
        SealPos pos = seal.getSealPos();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        if (inventory == null) {
            return;
        }
        requests.removeIf(ProvisionRequest::isInvalid);
        for (ProvisionRequest request : requests) {
            if (request.isOpen() && target(request).distSqr(pos.pos()) < 4096.0
                    && !this.findMatch(List.of(request.getStack())).stack().isEmpty()
                    && InventoryUtils.countTotalItemsIn(inventory, request.getStack(), requested(request)) > (this.props[5].value ? 1 : 0)) {
                Task task = new Task(pos, pos.pos());
                task.setPriority(request.getSeal() != null ? request.getSeal().getPriority() : 5);
                task.setLifespan((short) (request.getSeal() != null ? 10 : 31000));
                TaskHandler.addTask(level, task);
                request.setLinkedTask(task);
                task.setLinkedProvision(request);
                break;
            }
        }
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        ProvisionRequest request = task.getLinkedProvision();
        if (request != null) {
            if (task.getData() == FETCH) {
                this.fetch(level, golem, task, request);
            } else {
                deliver(level, golem, task, request);
            }
        }
        task.setSuspended(true);
        return true;
    }

    private void fetch(ServerLevel level, IGolemAPI golem, Task task, ProvisionRequest request) {
        SealPos pos = task.getSealPos();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        if (inventory == null) {
            return;
        }
        int amount = this.props[4].value ? 1 : request.getStack().getCount();
        if (this.props[5].value) {
            amount = Math.min(amount, InventoryUtils.countTotalItemsIn(inventory, request.getStack(), requested(request)) - 1);
        }
        amount = Math.min(amount, golem.canCarryAmount(request.getStack()));
        if (amount <= 0) {
            return;
        }
        ItemStack left = golem.holdItem(InventoryUtils.removeStackFrom(inventory, request.getStack().copyWithCount(amount), requested(request)));
        if (!left.isEmpty()) {
            InventoryUtils.ejectStackAt(level, pos.pos().relative(pos.face()), pos.face().getOpposite(), left);
        }
        playPickup(level, golem, 2.0F);
        golem.addRankXp(1);
        golem.swingArm();
        if (request.getSeal() != null) {
            request.setInvalid(true); // it is content with a golem that has it in hand
        } else if (request.getEntity() != null || request.getPos() != null) {
            Task next = request.getEntity() != null ? new Task(pos, request.getEntity()) : new Task(pos, request.getPos());
            next.setPriority(task.getPriority());
            next.setData(request.getEntity() != null ? TO_ENTITY : TO_BLOCK);
            next.setLifespan((short) 31000);
            TaskHandler.addTask(level, next);
            request.setLinkedTask(next);
            next.setLinkedProvision(request);
        }
    }

    private static void deliver(ServerLevel level, IGolemAPI golem, Task task, ProvisionRequest request) {
        ItemStack wanted = request.getStack();
        ItemStack dropped = golem.dropItem(wanted);
        if (dropped.getCount() < wanted.getCount()) {
            ItemStack more = wanted.copyWithCount(wanted.getCount() - dropped.getCount());
            if (task.getData() == TO_ENTITY) {
                GolemHelper.requestProvisioning(level, request.getEntity(), more, request.getUI());
            } else {
                GolemHelper.requestProvisioning(level, request.getPos(), request.getSide(), more, request.getUI());
            }
        }
        if (task.getData() == TO_ENTITY) {
            InventoryUtils.dropItemAtEntity(level, dropped, request.getEntity());
        } else {
            ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, request.getPos(), request.getSide());
            if (inventory != null) {
                golem.holdItem(ItemUtil.insertItemReturnRemaining(inventory, dropped, false, null));
            } else {
                InventoryUtils.ejectStackAt(level, request.getPos().relative(request.getSide()), request.getSide().getOpposite(), dropped);
            }
        }
        playPickup(level, golem, 1.0F);
        golem.swingArm();
        request.setInvalid(true);
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ProvisionRequest request = task.getLinkedProvision();
        EntityThaumcraftGolem entity = (EntityThaumcraftGolem) golem;
        if (request == null || !entity.isWithinHome(target(request)) || !entity.isValidFor(request.getSeal())) {
            return false;
        }
        boolean carrying = golem.isCarrying(request.getStack());
        return task.getData() == FETCH ? !carrying && golem.canCarry(request.getStack(), true) : carrying;
    }

    @Override
    public void onTaskSuspension(ServerLevel level, Task task) {
        ProvisionRequest request = task.getLinkedProvision();
        if (request != null && request.getLinkedTask() == task) { // 1.12 also took it from the golem on its way with it
            request.setLinkedTask(null);
        }
        task.setLinkedProvision(null);
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return InventoryUtils.getItemHandlerAt(level, pos, side) != null;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getForbiddenTags() {
        return List.of(EnumGolemTrait.CLUMSY);
    }
}
