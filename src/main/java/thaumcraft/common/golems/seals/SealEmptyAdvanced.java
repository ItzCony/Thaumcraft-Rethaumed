package thaumcraft.common.golems.seals;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigToggles;

/** Port of 1.12.2 SealEmptyAdvanced. */
public class SealEmptyAdvanced extends SealEmpty implements ISealConfigToggles {
    @Override
    public String getKey() {
        return "thaumcraft:empty_advanced";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    /** When it is to go round its whitelist, one entry at a time. */
    @Override
    protected List<ItemStack> getInv(int turn) {
        if (this.props[4].value && !this.isBlacklist()) {
            List<ItemStack> wanted = this.getInv().stream().filter(stack -> !stack.isEmpty()).toList();
            if (!wanted.isEmpty()) {
                return List.of(wanted.get(Math.floorMod(turn, wanted.size())));
            }
        }
        return super.getInv(turn);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.SMART);
    }
}
