package thaumcraft.api.baubles;

import java.util.List;

/** Port of BaubleType of the mod Baubles 1.5.2, which 1.12 Thaumcraft required: the slots that take each kind. */
public enum BaubleType {
    AMULET(0),
    RING(1, 2),
    BELT(3),
    TRINKET(0, 1, 2, 3, 4, 5, 6),
    HEAD(4),
    BODY(5),
    CHARM(6);

    private final List<Integer> validSlots;

    BaubleType(Integer... validSlots) {
        this.validSlots = List.of(validSlots);
    }

    public List<Integer> getValidSlots() {
        return this.validSlots;
    }

    public boolean hasSlot(int slot) {
        return this.validSlots.contains(slot);
    }
}
