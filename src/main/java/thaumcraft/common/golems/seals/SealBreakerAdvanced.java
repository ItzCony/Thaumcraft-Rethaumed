package thaumcraft.common.golems.seals;

import java.util.List;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;

/** Port of 1.12.2 SealBreakerAdvanced. */
public class SealBreakerAdvanced extends SealBreaker implements ISealConfigToggles {
    @Override
    public String getKey() {
        return "thaumcraft:breaker_advanced";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    public SealBreakerAdvanced() {
        super(new SealToggle(true, "pmeta", "golem.prop.meta"), new SealToggle(false, "psilk", "golem.prop.silk"));
    }

    @Override
    protected boolean isSilky() {
        return this.props[1].value;
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.BREAKER, EnumGolemTrait.SMART);
    }
}
