package thaumcraft.common.items.casters.foci;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.entities.projectile.EntityFocusProjectile;

/** Port of 1.12.2 FocusMediumProjectile: an orb that flies, bounces or seeks. */
public class FocusMediumProjectile extends FocusMedium {
    @Override
    public String getResearch() {
        return "FOCUSPROJECTILE@2";
    }

    @Override
    public String getKey() {
        return "thaumcraft.PROJECTILE";
    }

    @Override
    public int getComplexity() {
        return 4 + (this.getSettingValue("speed") - 1) / 2 + switch (this.getSettingValue("option")) {
            case EntityFocusProjectile.BOUNCY -> 3;
            case EntityFocusProjectile.SEEKING_HOSTILE, EntityFocusProjectile.SEEKING_FRIENDLY -> 5;
            default -> 0;
        };
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET, EnumSupplyType.TRAJECTORY};
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        FocusPackage rest = this.getRemainingPackage();
        return rest != null && rest.getCaster() != null && rest.world.addFreshEntity(new EntityFocusProjectile(rest,
                this.getSettingValue("speed") / 3.0F, trajectory, this.getSettingValue("option")));
    }

    @Override
    public boolean hasIntermediary() {
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {
                new NodeSetting("option", "focus.common.options", new NodeSetting.NodeSettingIntList(new int[] {0, 1, 2, 3}, new String[] {
                        "focus.common.none", "focus.projectile.bouncy", "focus.projectile.seeking.hostile", "focus.projectile.seeking.friendly"}),
                        "FOCUSPROJECTILE"),
                new NodeSetting("speed", "focus.projectile.speed", new NodeSetting.NodeSettingIntRange(1, 5))};
    }

    @Override
    public Aspect getAspect() {
        return Aspect.MOTION;
    }
}
