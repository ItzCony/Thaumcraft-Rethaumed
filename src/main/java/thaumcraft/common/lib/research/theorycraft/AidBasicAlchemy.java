package thaumcraft.common.lib.research.theorycraft;

import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 AidBasicAlchemy. */
public class AidBasicAlchemy implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return ModBlocks.CRUCIBLE.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardConcentrate.class, CardReactions.class, CardSynthesis.class};
    }
}
