package thaumcraft.common.lib.research.theorycraft;

import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 AidBasicInfusion. */
public class AidBasicInfusion implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return ModBlocks.INFUSION_MATRIX.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardMeasure.class, CardChannel.class, CardInfuse.class};
    }
}
