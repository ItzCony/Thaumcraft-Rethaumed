package thaumcraft.common.golems.seals;

import java.util.List;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

/** Port of 1.12.2 SealPickupAdvanced. */
public class SealPickupAdvanced extends SealPickup implements ISealConfigToggles {
    @Override
    public String getKey() {
        return "thaumcraft:pickup_advanced";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.SMART);
    }
}
