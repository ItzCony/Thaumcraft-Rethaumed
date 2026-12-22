package thaumcraft.api.research.theorycraft;

/** Port of 1.12.2 ITheorycraftAid: something near the research table that adds its own cards to the deck. */
public interface ITheorycraftAid {
    /** A Block, an ItemStack of a block, or the Class of an entity. */
    Object getAidObject();

    /** A card may be there several times. */
    Class<TheorycraftCard>[] getCards();
}
