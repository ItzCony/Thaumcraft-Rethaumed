package thaumcraft.common.items.casters.foci;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.entities.monster.EntitySpellBat;

/** Port of 1.12.2 FocusMediumSpellBat: a bat that bites with the rest of the focus. */
public class FocusMediumSpellBat extends FocusMedium {
    @Override
    public String getResearch() {
        return "FOCUSSPELLBAT";
    }

    @Override
    public String getKey() {
        return "thaumcraft.SPELLBAT";
    }

    @Override
    public Aspect getAspect() {
        return Aspect.BEAST;
    }

    @Override
    public int getComplexity() {
        return 8;
    }

    @Override
    public boolean hasIntermediary() {
        return true;
    }

    @Override
    public float getPowerMultiplier() {
        return 0.33F;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {new NodeSetting("target", "focus.common.target",
                new NodeSetting.NodeSettingIntList(new int[] {0, 1}, new String[] {"focus.common.enemy", "focus.common.friend"}))};
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        FocusPackage rest = this.getRemainingPackage();
        if (rest == null || rest.getCaster() == null) {
            return false;
        }
        EntitySpellBat bat = new EntitySpellBat(rest, this.getSettingValue("target") == 1);
        bat.setPos(trajectory.source());
        return rest.world.addFreshEntity(bat);
    }
}
