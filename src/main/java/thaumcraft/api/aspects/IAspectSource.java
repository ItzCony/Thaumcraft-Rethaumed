package thaumcraft.api.aspects;

/** Port of 1.12.2 {@code thaumcraft.api.aspects.IAspectSource}: a container that devices may draw essentia from through the air. */
public interface IAspectSource extends IAspectContainer {
    boolean isBlocked();
}
