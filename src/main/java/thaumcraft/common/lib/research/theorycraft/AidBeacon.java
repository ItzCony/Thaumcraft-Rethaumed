package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 AidBeacon. */
public class AidBeacon implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return new ItemStack(Blocks.BEACON);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardBeacon.class};
    }
}
