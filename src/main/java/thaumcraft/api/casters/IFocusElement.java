package thaumcraft.api.casters;

import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IFocusElement: a part that a focus is put together of. */
public interface IFocusElement {
    String getKey();

    /** The research without which it cannot be used, null when there is none. */
    @Nullable String getResearch();

    EnumUnitType getType();

    enum EnumUnitType {
        EFFECT, MEDIUM, MOD, PACKAGE
    }
}
