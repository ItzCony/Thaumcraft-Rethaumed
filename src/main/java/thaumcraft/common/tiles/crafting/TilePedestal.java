package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TilePedestal: a single item, visible to the clients. */
public class TilePedestal extends TileSingleItem {
    public TilePedestal(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEDESTAL.get(), pos, state);
    }

    /** 5: a stabilizer held the item, 11: an unstable infusion threw it off, 12: the infusion is done. */
    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != 5 && id != 11 && id != 12) {
            return super.triggerEvent(id, param);
        }
        if (this.level != null && this.level.isClientSide()) {
            if (id == 5) {
                FXDispatcher.INSTANCE.drawPedestalShield(this.worldPosition);
            } else if (id == 11) {
                FXDispatcher.INSTANCE.drawBamf(this.worldPosition.above(), 0.75F, 0.0F, 0.5F, true, true, null);
            } else {
                FXDispatcher.INSTANCE.drawBamf(this.worldPosition.above(), true, true, null);
            }
        }
        return true;
    }
}
