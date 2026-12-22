package thaumcraft.common.items.casters.foci;

import net.minecraft.world.phys.HitResult;
import thaumcraft.api.casters.FocusModSplit;

/** Port of 1.12.2 FocusModSplitTarget: two things happen to one target. */
public class FocusModSplitTarget extends FocusModSplit {
    @Override
    public String getResearch() {
        return "FOCUSSPLIT";
    }

    @Override
    public String getKey() {
        return "thaumcraft.SPLITTARGET";
    }

    @Override
    public int getComplexity() {
        return 4;
    }

    @Override
    public EnumSupplyType[] mustBeSupplied() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET};
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET};
    }

    @Override
    public HitResult[] supplyTargets() {
        return this.getParent().supplyTargets();
    }

    @Override
    public boolean execute() {
        return true;
    }
}
