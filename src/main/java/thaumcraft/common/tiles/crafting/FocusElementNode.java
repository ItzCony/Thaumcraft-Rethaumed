package thaumcraft.common.tiles.crafting;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusNode;

/** Port of 1.12.2 FocusElementNode: a place in the tree of a {@link FocusTree}, still empty while it has no node. */
public class FocusElementNode {
    public int x;
    public int y;
    public int id;
    public boolean target;
    public boolean trajectory;
    public int parent = -1;
    public int[] children = new int[0];
    /** Every further element of a kind costs half as much more. */
    public float complexityMultiplier = 1.0F;
    public @Nullable FocusNode node;

    public float getPower(Map<Integer, FocusElementNode> data) {
        if (this.node == null) {
            return 1.0F;
        }
        FocusElementNode above = data.get(this.parent);
        return this.node.getPowerMultiplier() * (above != null && above.node != null ? above.getPower(data) : 1.0F);
    }

    public void deserialize(CompoundTag nbt) {
        this.x = nbt.getIntOr("x", 0);
        this.y = nbt.getIntOr("y", 0);
        this.id = nbt.getIntOr("id", 0);
        this.target = nbt.getBooleanOr("target", false);
        this.trajectory = nbt.getBooleanOr("trajectory", false);
        this.parent = nbt.getIntOr("parent", 0);
        this.children = nbt.getIntArray("children").orElseGet(() -> new int[0]);
        this.complexityMultiplier = nbt.getFloatOr("complexity", 0.0F);
        if (FocusEngine.getElement(nbt.getStringOr("key", "")) instanceof FocusNode element) {
            this.node = element;
            element.getSettingList().forEach(key -> element.getSetting(key).setValue(nbt.getIntOr("setting." + key, 0)));
        }
    }

    public CompoundTag serialize() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("x", this.x);
        nbt.putInt("y", this.y);
        nbt.putInt("id", this.id);
        nbt.putBoolean("target", this.target);
        nbt.putBoolean("trajectory", this.trajectory);
        nbt.putInt("parent", this.parent);
        nbt.putIntArray("children", this.children);
        nbt.putFloat("complexity", this.complexityMultiplier);
        if (this.node != null) {
            nbt.putString("key", this.node.getKey());
            this.node.getSettingList().forEach(key -> nbt.putInt("setting." + key, this.node.getSettingValue(key)));
        }
        return nbt;
    }
}
