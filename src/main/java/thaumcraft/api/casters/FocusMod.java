package thaumcraft.api.casters;

import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;

/** Port of 1.12.2 FocusMod: changes the targets or trajectories on their way. */
public abstract class FocusMod extends FocusNode {
    @Override
    public EnumUnitType getType() {
        return EnumUnitType.MOD;
    }

    public abstract boolean execute();

    @Override
    public @Nullable Aspect getAspect() {
        return null;
    }
}
