package thaumcraft.common.tiles.crafting;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.container.ContainerVoidSiphon;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 TileVoidSiphon: turns the energy of flux rifts into void seeds, which makes them less stable. */
public class TileVoidSiphon extends TileSingleItem implements MenuProvider {
    private static final int PROGREQ = 2000;

    private int counter;
    public int progress;

    public TileVoidSiphon(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VOID_SIPHON.get(), pos, state);
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileVoidSiphon tile) {
        tile.counter++;
        if (tile.counter % 20 != 0 || !tile.isEnabled() || tile.progress >= PROGREQ || !tile.hasRoom()) {
            return;
        }
        boolean drawn = false;
        for (EntityFluxRift rift : tile.getValidRifts()) {
            double amount = Math.sqrt(rift.getRiftSize());
            tile.progress = (int) (tile.progress + amount);
            rift.setRiftStability((float) (rift.getRiftStability() - amount / 15.0));
            if (level.getRandom().nextInt(33) == 0) {
                rift.setRiftSize(rift.getRiftSize() - 1);
            }
            drawn = true;
        }
        if (!drawn) {
            return;
        }
        if (tile.counter % 40 == 0) {
            level.blockEvent(pos, state.getBlock(), 5, tile.counter);
        }
        if (tile.progress >= PROGREQ) {
            tile.progress -= PROGREQ;
            tile.setTheItem(new ItemStack(ModItems.VOID_SEED.get(), tile.getTheItem().getCount() + 1));
        }
        tile.setChanged();
    }

    public boolean isEnabled() {
        return this.level != null && !this.level.hasNeighborSignal(this.worldPosition);
    }

    private boolean hasRoom() {
        return this.getTheItem().getCount() < ModItems.VOID_SEED.get().getDefaultMaxStackSize();
    }

    /** Those near by with nothing solid between; the first block of the way does not count. */
    private List<EntityFluxRift> getValidRifts() {
        Vec3 top = Vec3.upFromBottomCenterOf(this.worldPosition, 1.0);
        Vec3 centre = this.worldPosition.getCenter();
        return this.level.getEntitiesOfClass(EntityFluxRift.class, new AABB(centre, centre).inflate(8.0), rift -> {
            if (rift.getRiftSize() < 2) {
                return false;
            }
            Vec3 from = top.add(rift.position().subtract(top).normalize());
            return this.level.clip(new ClipContext(from, rift.position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    CollisionContext.empty())).getType() == HitResult.Type.MISS;
        });
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != 5) {
            return super.triggerEvent(id, param);
        }
        if (this.level != null && this.level.isClientSide()) {
            Vec3 to = Vec3.upFromBottomCenterOf(this.worldPosition, 0.5625);
            for (EntityFluxRift rift : this.getValidRifts()) {
                FXDispatcher.INSTANCE.voidStreak(rift.getX(), rift.getY(), rift.getZ(), to.x, to.y, to.z, param, 0.04F);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ inventory: only taken from

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerVoidSiphon(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putShort("progress", (short) this.progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getShortOr("progress", (short) 0);
    }
}
