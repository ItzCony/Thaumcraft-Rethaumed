package thaumcraft.api.casters;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;

/** Port of 1.12.2 FocusNode: an element that gets targets or trajectories from the one before it and has some for the next. */
public abstract class FocusNode implements IFocusElement {
    private @Nullable FocusPackage pack;
    private @Nullable FocusNode parent;
    private final Map<String, NodeSetting> settings = new HashMap<>();

    public FocusNode() {
        this.initialize();
    }

    public String getUnlocalizedName() {
        return this.getKey() + ".name";
    }

    public String getUnlocalizedText() {
        return this.getKey() + ".text";
    }

    public abstract int getComplexity();

    public abstract @Nullable Aspect getAspect();

    public abstract EnumSupplyType @Nullable [] mustBeSupplied();

    public abstract EnumSupplyType @Nullable [] willSupply();

    public boolean canSupply(EnumSupplyType type) {
        return this.willSupply() != null && List.of(this.willSupply()).contains(type);
    }

    public HitResult @Nullable [] supplyTargets() {
        return null;
    }

    public Trajectory @Nullable [] supplyTrajectories() {
        return null;
    }

    public final void setPackage(@Nullable FocusPackage pack) {
        this.pack = pack;
    }

    public final @Nullable FocusPackage getPackage() {
        return this.pack;
    }

    /** What comes after this node, for a projectile and the like to carry; null when nothing does. */
    public final @Nullable FocusPackage getRemainingPackage() {
        FocusPackage p = this.getPackage();
        List<IFocusElement> rest = new ArrayList<>(p.nodes.subList(p.getExecutionIndex() + 1, p.nodes.size()));
        if (rest.isEmpty()) {
            return null;
        }
        FocusPackage remaining = new FocusPackage();
        remaining.setUniqueID(p.getUniqueID());
        remaining.world = p.world;
        remaining.multiplyPower(p.getPower());
        remaining.nodes.addAll(rest);
        remaining.setCasterUUID(p.getCasterUUID());
        return remaining;
    }

    public final @Nullable FocusNode getParent() {
        return this.parent;
    }

    public final void setParent(@Nullable FocusNode parent) {
        this.parent = parent;
    }

    public final Set<String> getSettingList() {
        return this.settings.keySet();
    }

    public final NodeSetting getSetting(String key) {
        return this.settings.get(key);
    }

    public final int getSettingValue(String key) {
        return this.settings.containsKey(key) ? this.settings.get(key).getValue() : 0;
    }

    public NodeSetting @Nullable [] createSettings() {
        return null;
    }

    public final void initialize() {
        NodeSetting[] set = this.createSettings();
        if (set != null) {
            for (NodeSetting setting : set) {
                this.settings.put(setting.key, setting);
            }
        }
    }

    public float getPowerMultiplier() {
        return 1.0F;
    }

    /** Whether a focus may have only one of these. */
    public boolean isExclusive() {
        return false;
    }

    public enum EnumSupplyType {
        TARGET, TRAJECTORY
    }
}
