package thaumcraft.common.lib.research.theorycraft;

import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 AidBasicArtifice. */
public class AidBasicArtifice implements ITheorycraftAid {
    @Override
    public Object getAidObject() {
        return ModBlocks.ARCANE_WORKBENCH.get();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardCalibrate.class, CardTinker.class, CardMindOverMatter.class};
    }
}
