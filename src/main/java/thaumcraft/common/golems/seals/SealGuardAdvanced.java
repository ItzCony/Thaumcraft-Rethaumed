package thaumcraft.common.golems.seals;

import java.util.List;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

/** Port of 1.12.2 SealGuardAdvanced: one may choose whom it attacks. */
public class SealGuardAdvanced extends SealGuard implements ISealConfigToggles {
    @Override
    public String getKey() {
        return "thaumcraft:guard_advanced";
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.FIGHTER, EnumGolemTrait.SMART);
    }
}
