package thaumcraft.common.items.casters.foci;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.entities.projectile.EntityFocusMine;

/** Port of 1.12.2 FocusMediumMine: waits on the ground for someone to come near. */
public class FocusMediumMine extends FocusMedium {
    @Override
    public String getResearch() {
        return "FOCUSMINE";
    }

    @Override
    public String getKey() {
        return "thaumcraft.MINE";
    }

    @Override
    public Aspect getAspect() {
        return Aspect.TRAP;
    }

    @Override
    public int getComplexity() {
        return 4;
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET, EnumSupplyType.TRAJECTORY};
    }

    @Override
    public boolean hasIntermediary() {
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {new NodeSetting("target", "focus.common.target",
                new NodeSetting.NodeSettingIntList(new int[] {0, 1}, new String[] {"focus.common.enemy", "focus.common.friend"}))};
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        FocusPackage rest = this.getRemainingPackage();
        return rest != null && rest.getCaster() != null
                && rest.world.addFreshEntity(new EntityFocusMine(rest, trajectory, this.getSettingValue("target") == 1));
    }
}
