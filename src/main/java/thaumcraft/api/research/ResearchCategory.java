package thaumcraft.api.research;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * Port of 1.12.2 ResearchCategory: a tab of the Thaumonomicon.
 *
 * @param researchKey the research that opens the tab, null when it is always there
 * @param formula     how much each aspect of a scanned thing teaches about this category
 */
public record ResearchCategory(String key, @Nullable String researchKey, AspectList formula, Identifier icon,
                               Identifier background, Identifier background2) {
    public int applyFormula(AspectList aspects) {
        double total = 0.0;
        for (Aspect aspect : this.formula.getAspects()) {
            total += aspects.getAmount(aspect) * (this.formula.getAmount(aspect) / 10.0);
        }
        return total > 0.0 ? Mth.ceil(Math.sqrt(total)) : 0;
    }
}
