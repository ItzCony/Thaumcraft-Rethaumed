package thaumcraft.api.casters;

/** Port of 1.12.2 FocusMedium: how the magic gets to its target. */
public abstract class FocusMedium extends FocusNode {
    @Override
    public EnumUnitType getType() {
        return EnumUnitType.MEDIUM;
    }

    @Override
    public final EnumSupplyType[] mustBeSupplied() {
        return this instanceof FocusMediumRoot ? null : new EnumSupplyType[] {EnumSupplyType.TRAJECTORY};
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET};
    }

    /** Whether something else, like a projectile, runs the rest of the package. */
    public boolean hasIntermediary() {
        return false;
    }

    public boolean execute(Trajectory trajectory) {
        return true;
    }
}
