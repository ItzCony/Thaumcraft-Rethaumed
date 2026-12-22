package thaumcraft.api.aspects;

import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 {@code thaumcraft.api.aspects.IAspectContainer}: a block entity that holds essentia. */
public interface IAspectContainer {
    AspectList getAspects();

    void setAspects(AspectList aspects);

    boolean doesContainerAccept(Aspect tag);

    /** @return what did not fit */
    int addToContainer(Aspect tag, int amount);

    /** All or nothing. */
    boolean takeFromContainer(@Nullable Aspect tag, int amount);

    boolean doesContainerContainAmount(Aspect tag, int amount);

    int containerContains(Aspect tag);
}
