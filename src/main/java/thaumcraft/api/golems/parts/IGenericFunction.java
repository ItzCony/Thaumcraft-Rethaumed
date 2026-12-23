package thaumcraft.api.golems.parts;

import thaumcraft.api.golems.IGolemAPI;

/** Port of 1.12.2 IGenericFunction. */
public interface IGenericFunction {
    /** Every tick, on both sides. */
    void onUpdateTick(IGolemAPI golem);
}
