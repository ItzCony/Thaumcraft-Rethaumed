package thaumcraft.api.golems.seals;

/** Port of 1.12.2 ISealConfigToggles. */
public interface ISealConfigToggles {
    SealToggle[] getToggles();

    default void setToggle(int index, boolean value) {
        this.getToggles()[index].value = value;
    }

    class SealToggle {
        public boolean value;
        /** What it is saved as. */
        public final String key;
        /** Translation key. */
        public final String name;

        public SealToggle(boolean value, String key, String name) {
            this.value = value;
            this.key = key;
            this.name = name;
        }
    }
}
