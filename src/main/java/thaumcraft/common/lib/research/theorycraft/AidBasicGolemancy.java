package thaumcraft.common.lib.research.theorycraft;

import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 AidBasicGolemancy. */
public class AidBasicGolemancy implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return ModBlocks.GOLEM_BUILDER.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardSculpting.class, CardScripting.class, CardSynergy.class};
    }
}
