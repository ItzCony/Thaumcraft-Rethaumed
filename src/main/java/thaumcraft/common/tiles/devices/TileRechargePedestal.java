package thaumcraft.common.tiles.devices;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.items.IRechargable;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileRechargePedestal: moves up to 5 vis from the aura into its item twice a second. */
public class TileRechargePedestal extends TileSingleItem implements IAspectContainer {
    private int counter;

    public TileRechargePedestal(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RECHARGE_PEDESTAL.get(), pos, state);
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileRechargePedestal tile) {
        if (tile.counter++ % 10 == 0 && RechargeHelper.rechargeItem(level, tile.getTheItem(), pos, null, 5) > 0.0F) {
            tile.sync();
            List<Aspect> primals = Aspect.getPrimalAspects();
            // sic: only the lowest byte of the colour, the blue, reaches the clients
            level.blockEvent(pos, state.getBlock(), 5, primals.get(level.getRandom().nextInt(primals.size())).getColor());
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != 5) {
            return super.triggerEvent(id, param);
        }
        if (this.level != null && this.level.isClientSide()) {
            RandomSource random = this.level.getRandom();
            BlockPos above = this.worldPosition.above();
            FXDispatcher.INSTANCE.visSparkle(above.getX() + random.nextInt(3) - random.nextInt(3), above.getY() + random.nextInt(3),
                    above.getZ() + random.nextInt(3) - random.nextInt(3), above.getX(), above.getY(), above.getZ(), param);
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof IRechargable && super.canPlaceItem(slot, stack);
    }

    // ---------------------------------------------------------------- the vis in the item, for goggles and the like

    @Override
    public @Nullable AspectList getAspects() {
        int charge = RechargeHelper.getCharge(this.getTheItem());
        return charge < 0 ? null : new AspectList().add(Aspect.ENERGY, charge);
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        return 0;
    }

    @Override
    public boolean takeFromContainer(Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return 0;
    }
}
