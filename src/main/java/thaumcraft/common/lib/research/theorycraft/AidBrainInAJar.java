package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.world.item.ItemStack;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 AidBrainInAJar. */
public class AidBrainInAJar implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return new ItemStack(ModBlocks.JAR_BRAIN.get());
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardDarkWhispers.class};
    }
}
