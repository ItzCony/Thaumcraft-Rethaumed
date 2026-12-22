package thaumcraft.api.casters;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 NodeSetting: a number of a focus element that its maker can choose. */
public class NodeSetting {
    public final String key;
    public final String description;
    public final INodeSettingType type;
    private final @Nullable String research;
    /** The place of the value among those of the type, not the value. */
    private int value;

    public NodeSetting(String key, String description, INodeSettingType type, @Nullable String research) {
        this.key = key;
        this.description = description;
        this.type = type;
        this.research = research;
        this.value = type.getDefault();
    }

    public NodeSetting(String key, String description, INodeSettingType type) {
        this(key, description, type, null);
    }

    public int getValue() {
        return this.type.getValue(this.value);
    }

    /** Goes up to the wanted value, or to the last one when there is no such. */
    public void setValue(int wanted) {
        int last = -1;
        this.value = 0;
        while (this.getValue() != wanted && last != this.value) {
            last = this.value;
            this.increment();
        }
    }

    public @Nullable String getResearch() {
        return this.research;
    }

    public Component getValueText() {
        return Component.translatable(this.type.getValueText(this.value));
    }

    public void increment() {
        this.value = this.type.clamp(this.value + 1);
    }

    public void decrement() {
        this.value = this.type.clamp(this.value - 1);
    }

    public INodeSettingType getType() {
        return this.type;
    }

    public Component getLocalizedName() {
        return Component.translatable(this.description);
    }

    public interface INodeSettingType {
        int getDefault();

        int clamp(int old);

        int getValue(int value);

        String getValueText(int value);
    }

    public record NodeSettingIntList(int[] values, String[] descriptions) implements INodeSettingType {
        @Override
        public int getDefault() {
            return 0;
        }

        @Override
        public int clamp(int old) {
            return Mth.clamp(old, 0, this.values.length - 1);
        }

        @Override
        public int getValue(int value) {
            return this.values[this.clamp(value)];
        }

        @Override
        public String getValueText(int value) {
            return this.descriptions[value];
        }
    }

    public record NodeSettingIntRange(int min, int max) implements INodeSettingType {
        @Override
        public int getDefault() {
            return this.min;
        }

        @Override
        public int clamp(int old) {
            return Mth.clamp(old, this.min, this.max);
        }

        @Override
        public int getValue(int value) {
            return this.clamp(value);
        }

        @Override
        public String getValueText(int value) {
            return "" + this.getValue(value);
        }
    }
}
