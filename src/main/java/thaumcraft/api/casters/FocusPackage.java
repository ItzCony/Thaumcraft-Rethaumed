package thaumcraft.api.casters;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FocusPackage: all the elements of a focus in their order, and how a cast of it is going. */
public class FocusPackage implements IFocusElement {
    /** Not saved, unlike in 1.12: whoever carries the package knows where it is. */
    public @Nullable Level world;
    private @Nullable LivingEntity caster;
    private @Nullable UUID casterUUID;
    private float power = 1.0F;
    private int complexity;
    private int index;
    private @Nullable UUID uid;
    public final List<IFocusElement> nodes = Collections.synchronizedList(new ArrayList<>());

    public FocusPackage() {}

    public FocusPackage(LivingEntity caster) {
        this.world = caster.level();
        this.caster = caster;
        this.casterUUID = caster.getUUID();
    }

    @Override
    public String getKey() {
        return "thaumcraft.PACKAGE";
    }

    @Override
    public @Nullable String getResearch() {
        return null;
    }

    @Override
    public EnumUnitType getType() {
        return EnumUnitType.PACKAGE;
    }

    public int getComplexity() {
        return this.complexity;
    }

    public void setComplexity(int complexity) {
        this.complexity = complexity;
    }

    public @Nullable UUID getUniqueID() {
        return this.uid;
    }

    public void setUniqueID(@Nullable UUID id) {
        this.uid = id;
    }

    public int getExecutionIndex() {
        return this.index;
    }

    public void setExecutionIndex(int index) {
        this.index = index;
    }

    public void addNode(IFocusElement element) {
        this.nodes.add(element);
    }

    public @Nullable UUID getCasterUUID() {
        return this.caster != null ? this.caster.getUUID() : this.casterUUID;
    }

    public void setCasterUUID(@Nullable UUID casterUUID) {
        this.casterUUID = casterUUID;
    }

    /** Null when it is not around. */
    public @Nullable LivingEntity getCaster() {
        if (this.caster == null && this.world != null && this.casterUUID != null
                && this.world.getEntity(this.casterUUID) instanceof LivingEntity living && living.isAlive()) {
            this.caster = living;
        }
        return this.caster;
    }

    /** A part of a split goes on in the name of the whole. In 1.12 it kept who made the focus, and where. */
    void continues(FocusPackage whole) {
        this.world = whole.world;
        this.caster = whole.getCaster();
        this.casterUUID = whole.getCasterUUID();
        this.uid = whole.uid;
        this.multiplyPower(whole.power);
    }

    /** Those behind a split as well. */
    public FocusEffect[] getFocusEffects() {
        List<FocusEffect> effects = new ArrayList<>();
        collectEffects(this, effects);
        return effects.toArray(FocusEffect[]::new);
    }

    private static void collectEffects(FocusPackage pack, List<FocusEffect> effects) {
        for (IFocusElement element : pack.nodes) {
            switch (element) {
                case FocusEffect effect -> effects.add(effect);
                case FocusPackage inner -> collectEffects(inner, effects);
                case FocusModSplit split -> split.getSplitPackages().forEach(part -> collectEffects(part, effects));
                default -> {}
            }
        }
    }

    public void deserialize(CompoundTag nbt) {
        this.uid = nbt.read("uid", UUIDUtil.CODEC).orElse(null);
        this.index = nbt.getIntOr("index", 0);
        this.casterUUID = nbt.read("casterUUID", UUIDUtil.CODEC).orElse(this.casterUUID);
        this.power = nbt.getFloatOr("power", 0.0F);
        this.complexity = nbt.getIntOr("complexity", 0);
        this.nodes.clear();
        for (CompoundTag tag : nbt.getListOrEmpty("nodes").compoundStream().toList()) {
            if (tag.getStringOr("type", "").equals(EnumUnitType.PACKAGE.name())) {
                FocusPackage inner = new FocusPackage();
                inner.deserialize(tag.getCompoundOrEmpty("package"));
                this.nodes.add(inner);
                break;
            }
            IFocusElement element = FocusEngine.getElement(tag.getStringOr("key", ""));
            if (element == null) {
                continue;
            }
            if (element instanceof FocusNode node) {
                node.getSettingList().forEach(key -> node.getSetting(key).setValue(tag.getIntOr("setting." + key, 0)));
            }
            if (element instanceof FocusModSplit split) {
                split.deserialize(tag.getCompoundOrEmpty("packages"));
            }
            this.addNode(element);
        }
    }

    public CompoundTag serialize() {
        CompoundTag nbt = new CompoundTag();
        nbt.storeNullable("uid", UUIDUtil.CODEC, this.uid);
        nbt.putInt("index", this.index);
        nbt.storeNullable("casterUUID", UUIDUtil.CODEC, this.getCasterUUID());
        nbt.putFloat("power", this.power);
        nbt.putInt("complexity", this.complexity);
        ListTag list = new ListTag();
        synchronized (this.nodes) {
            for (IFocusElement element : this.nodes) {
                CompoundTag tag = new CompoundTag();
                tag.putString("type", element.getType().name());
                tag.putString("key", element.getKey());
                list.add(tag);
                if (element instanceof FocusPackage inner) {
                    tag.put("package", inner.serialize());
                    break;
                }
                if (element instanceof FocusNode node) {
                    node.getSettingList().forEach(key -> tag.putInt("setting." + key, node.getSettingValue(key)));
                }
                if (element instanceof FocusModSplit split) {
                    tag.put("packages", split.serialize());
                }
            }
        }
        nbt.put("nodes", list);
        return nbt;
    }

    public float getPower() {
        return this.power;
    }

    public void multiplyPower(float power) {
        this.power *= power;
    }

    public FocusPackage copy(LivingEntity caster) {
        FocusPackage copy = new FocusPackage(caster);
        copy.deserialize(this.serialize());
        return copy;
    }

    public void initialize(LivingEntity caster) {
        this.world = caster.level();
        if (this.nodes.getFirst() instanceof FocusMediumRoot root && root.supplyTargets() == null) {
            root.setupFromCaster(caster);
        }
    }

    /** The same for foci that do the same. */
    public int getSortingHelper() {
        StringBuilder all = new StringBuilder();
        for (IFocusElement element : this.nodes) {
            all.append(element.getKey());
            if (element instanceof FocusNode node) {
                node.getSettingList().forEach(key -> all.append(node.getSettingValue(key)));
            }
        }
        return all.toString().hashCode();
    }
}
