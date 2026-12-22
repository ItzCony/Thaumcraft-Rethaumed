package thaumcraft.common.items.casters.foci;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.entities.projectile.EntityFocusCloud;

/** Port of 1.12.2 FocusMediumCloud: a cloud that keeps on working on all that is in it. */
public class FocusMediumCloud extends FocusMedium {
    @Override
    public String getResearch() {
        return "FOCUSCLOUD";
    }

    @Override
    public String getKey() {
        return "thaumcraft.CLOUD";
    }

    @Override
    public Aspect getAspect() {
        return Aspect.ALCHEMY;
    }

    @Override
    public int getComplexity() {
        return 4 + this.getSettingValue("radius") * 2 + this.getSettingValue("duration") / 5;
    }

    @Override
    public boolean hasIntermediary() {
        return true;
    }

    @Override
    public float getPowerMultiplier() {
        return 0.5F;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {new NodeSetting("radius", "focus.common.radius", new NodeSetting.NodeSettingIntRange(1, 3)),
                new NodeSetting("duration", "focus.common.duration", new NodeSetting.NodeSettingIntRange(5, 30))};
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        FocusPackage rest = this.getRemainingPackage();
        return rest != null && rest.getCaster() != null && rest.world.addFreshEntity(new EntityFocusCloud(rest, trajectory,
                this.getSettingValue("radius"), this.getSettingValue("duration")));
    }
}
