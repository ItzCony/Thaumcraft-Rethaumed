package thaumcraft.api.casters;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Port of 1.12.2 FocusModSplit: more than one package goes on from here. */
public abstract class FocusModSplit extends FocusMod {
    private final List<FocusPackage> packages = new ArrayList<>();

    public final List<FocusPackage> getSplitPackages() {
        return this.packages;
    }

    public void deserialize(CompoundTag nbt) {
        this.packages.clear();
        nbt.getListOrEmpty("packages").compoundStream().forEach(tag -> {
            FocusPackage pack = new FocusPackage();
            pack.deserialize(tag);
            this.packages.add(pack);
        });
    }

    public CompoundTag serialize() {
        ListTag list = new ListTag();
        this.packages.forEach(pack -> list.add(pack.serialize()));
        CompoundTag nbt = new CompoundTag();
        nbt.put("packages", list);
        return nbt;
    }

    @Override
    public float getPowerMultiplier() {
        return 0.75F;
    }
}
