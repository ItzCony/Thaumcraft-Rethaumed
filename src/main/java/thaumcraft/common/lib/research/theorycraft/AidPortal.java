package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.world.level.block.Blocks;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 AidPortal. TODO(mobs): the portal of the cultists is one of them. */
public class AidPortal implements ITheorycraftAid {
    Object portal;

    public AidPortal(Object o) {
        this.portal = o;
    }

    @Override
    public Object getAidObject() {
        return this.portal;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<TheorycraftCard>[] getCards() {
        return new Class[] {CardPortal.class};
    }

    public static class AidPortalEnd extends AidPortal {
        public AidPortalEnd() {
            super(Blocks.END_PORTAL);
        }
    }

    public static class AidPortalNether extends AidPortal {
        public AidPortalNether() {
            super(Blocks.NETHER_PORTAL);
        }
    }
}
