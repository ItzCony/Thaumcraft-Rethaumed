package thaumcraft.api.research.theorycraft;

import java.util.HashMap;

/** Port of 1.12.2 TheorycraftManager: all aids and cards, by class name. */
public class TheorycraftManager {
    public static HashMap<String, ITheorycraftAid> aids = new HashMap<>();
    public static HashMap<String, Class<? extends TheorycraftCard>> cards = new HashMap<>();

    public static void registerAid(ITheorycraftAid aid) {
        aids.putIfAbsent(aid.getClass().getName(), aid);
    }

    public static void registerCard(Class<? extends TheorycraftCard> cardClass) {
        cards.putIfAbsent(cardClass.getName(), cardClass);
    }
}
