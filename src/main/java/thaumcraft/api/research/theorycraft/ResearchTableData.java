package thaumcraft.api.research.theorycraft;

import java.util.ArrayList;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;

/** Port of 1.12.2 ResearchTableData: the theory being worked on at a research table. */
public class ResearchTableData {
    public BlockEntity table;
    public String player = "";
    public int inspiration;
    public int inspirationStart;
    public int bonusDraws;
    public int placedCards;
    public int aidsChosen;
    public int penaltyStart;
    public ArrayList<Long> savedCards = new ArrayList<>();
    public ArrayList<String> aidCards = new ArrayList<>();
    public TreeMap<String, Integer> categoryTotals = new TreeMap<>();
    public ArrayList<String> categoriesBlocked = new ArrayList<>();
    public ArrayList<CardChoice> cardChoices = new ArrayList<>();
    public @Nullable CardChoice lastDraw;

    public ResearchTableData(BlockEntity tileResearchTable) {
        this.table = tileResearchTable;
    }

    public ResearchTableData(Player player, BlockEntity tileResearchTable) {
        this.player = player.getName().getString();
        this.table = tileResearchTable;
    }

    public boolean isComplete() {
        return this.inspiration <= 0;
    }

    public boolean hasTotal(String cat) {
        return this.categoryTotals.containsKey(cat);
    }

    public int getTotal(String cat) {
        return this.categoryTotals.getOrDefault(cat, 0);
    }

    public void addTotal(String cat, int amt) {
        int current = this.getTotal(cat) + amt;
        if (current <= 0) {
            this.categoryTotals.remove(cat);
        } else {
            this.categoryTotals.put(cat, current);
        }
    }

    public void addInspiration(int amt) {
        this.inspiration = Math.min(this.inspiration + amt, this.inspirationStart);
    }

    public void serialize(ValueOutput nbt) {
        nbt.putString("player", this.player);
        nbt.putInt("inspiration", this.inspiration);
        nbt.putInt("inspirationStart", this.inspirationStart);
        nbt.putInt("placedCards", this.placedCards);
        nbt.putInt("bonusDraws", this.bonusDraws);
        nbt.putInt("aidsChosen", this.aidsChosen);
        nbt.putInt("penaltyStart", this.penaltyStart);
        ValueOutput.ValueOutputList saved = nbt.childrenList("savedCards");
        this.savedCards.forEach(card -> saved.addChild().putLong("card", card));
        ValueOutput.ValueOutputList blocked = nbt.childrenList("categoriesBlocked");
        this.categoriesBlocked.forEach(category -> blocked.addChild().putString("category", category));
        ValueOutput.ValueOutputList totals = nbt.childrenList("categoryTotals");
        this.categoryTotals.forEach((category, total) -> {
            ValueOutput gt = totals.addChild();
            gt.putString("category", category);
            gt.putInt("total", total);
        });
        ValueOutput.ValueOutputList aids = nbt.childrenList("aidCards");
        this.aidCards.forEach(card -> aids.addChild().putString("aidCard", card));
        ValueOutput.ValueOutputList choices = nbt.childrenList("cardChoices");
        this.cardChoices.forEach(choice -> serializeCardChoice(choices.addChild(), choice));
        if (this.lastDraw != null) {
            serializeCardChoice(nbt.child("lastDraw"), this.lastDraw);
        }
    }

    private static void serializeCardChoice(ValueOutput nbt, CardChoice choice) {
        nbt.putString("cardChoice", choice.key);
        nbt.putBoolean("aid", choice.fromAid);
        nbt.putBoolean("select", choice.selected);
        choice.card.serialize(nbt.child("cardNBT"));
    }

    public void deserialize(ValueInput nbt) {
        this.player = nbt.getStringOr("player", "");
        this.inspiration = nbt.getIntOr("inspiration", 0);
        this.inspirationStart = nbt.getIntOr("inspirationStart", 0);
        this.placedCards = nbt.getIntOr("placedCards", 0);
        this.bonusDraws = nbt.getIntOr("bonusDraws", 0);
        this.aidsChosen = nbt.getIntOr("aidsChosen", 0);
        this.penaltyStart = nbt.getIntOr("penaltyStart", 0);
        this.savedCards = new ArrayList<>();
        nbt.childrenListOrEmpty("savedCards").forEach(gt -> this.savedCards.add(gt.getLongOr("card", 0L)));
        this.categoriesBlocked = new ArrayList<>();
        nbt.childrenListOrEmpty("categoriesBlocked").forEach(gt -> this.categoriesBlocked.add(gt.getStringOr("category", "")));
        this.categoryTotals = new TreeMap<>();
        nbt.childrenListOrEmpty("categoryTotals").forEach(gt -> this.categoryTotals.put(gt.getStringOr("category", ""), gt.getIntOr("total", 0)));
        this.aidCards = new ArrayList<>();
        nbt.childrenListOrEmpty("aidCards").forEach(gt -> this.aidCards.add(gt.getStringOr("aidCard", "")));
        this.cardChoices = new ArrayList<>();
        nbt.childrenListOrEmpty("cardChoices").forEach(gt -> {
            CardChoice choice = deserializeCardChoice(gt);
            if (choice != null) {
                this.cardChoices.add(choice);
            }
        });
        this.lastDraw = nbt.child("lastDraw").map(ResearchTableData::deserializeCardChoice).orElse(null);
    }

    private static @Nullable CardChoice deserializeCardChoice(ValueInput nbt) {
        String key = nbt.getStringOr("cardChoice", "");
        TheorycraftCard card = newCard(key);
        if (card == null) {
            return null;
        }
        nbt.child("cardNBT").ifPresent(card::deserialize);
        return new CardChoice(key, card, nbt.getBooleanOr("aid", false), nbt.getBooleanOr("select", false));
    }

    private boolean isCategoryBlocked(@Nullable String cat) {
        return this.categoriesBlocked.contains(cat);
    }

    /** @param draw 3 to use up a bonus draw, if there is one */
    public void drawCards(int draw, Player pe) {
        if (draw == 3) {
            if (this.bonusDraws > 0) {
                this.bonusDraws--;
            } else {
                draw = 2;
            }
        }

        this.cardChoices.clear();
        this.player = pe.getName().getString();
        ArrayList<String> availCats = this.getAvailableCategories(pe);
        ArrayList<String> drawnCards = new ArrayList<>();
        String[] cards = TheorycraftManager.cards.keySet().toArray(new String[0]);
        int failsafe = 0;

        while (draw > 0 && failsafe < 10000) {
            failsafe++;
            if (!this.aidCards.isEmpty() && pe.getRandom().nextFloat() <= 0.25) {
                int idx = pe.getRandom().nextInt(this.aidCards.size());
                String key = this.aidCards.get(idx);
                TheorycraftCard card = this.generateCard(key, pe);
                if (card == null || card.getInspirationCost() > this.inspiration || this.isCategoryBlocked(card.getResearchCategory())
                        || drawnCards.contains(key)) {
                    continue;
                }

                drawnCards.add(key);
                this.cardChoices.add(new CardChoice(key, card, true, false));
                this.aidCards.remove(idx);
            } else {
                String key = cards[pe.getRandom().nextInt(cards.length)];
                TheorycraftCard card = this.generateCard(key, pe);
                if (card == null || card.isAidOnly() || card.getInspirationCost() > this.inspiration
                        || card.getResearchCategory() != null && !availCats.contains(card.getResearchCategory())
                        || drawnCards.contains(key)) {
                    continue;
                }

                drawnCards.add(key);
                this.cardChoices.add(new CardChoice(key, card, false, false));
            }

            draw--;
        }
    }

    private static @Nullable TheorycraftCard newCard(String key) {
        Class<? extends TheorycraftCard> type = TheorycraftManager.cards.get(key);
        if (type == null) {
            return null;
        }
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            Thaumcraft.LOGGER.error("Cannot create the theorycraft card {}", key, e);
            return null;
        }
    }

    private @Nullable TheorycraftCard generateCard(String key, Player pe) {
        TheorycraftCard card = newCard(key);
        if (card == null) {
            return null;
        }
        card.setSeed(pe.getRandom().nextLong());
        return card.initialize(pe, this) ? card : null;
    }

    public void initialize(Player player, Set<String> aids) {
        this.inspirationStart = getAvailableInspiration(player);
        this.inspiration = this.inspirationStart - aids.size();

        for (String muk : aids) {
            ITheorycraftAid mu = TheorycraftManager.aids.get(muk);
            if (mu != null) {
                for (Class<TheorycraftCard> card : mu.getCards()) {
                    this.aidCards.add(card.getName());
                }
            }
        }
    }

    public ArrayList<String> getAvailableCategories(Player player) {
        ArrayList<String> cats = new ArrayList<>();

        for (ResearchCategory rc : ResearchCategories.CATEGORIES.values()) {
            if (!this.isCategoryBlocked(rc.key())
                    && (rc.researchKey() == null || ThaumcraftCapabilities.knowsResearchStrict(player, rc.researchKey()))) {
                cats.add(rc.key());
            }
        }

        return cats;
    }

    /** Five, and more for every important or hidden research the player finished; 15 at most. */
    public static int getAvailableInspiration(Player player) {
        float tot = 5.0F;

        for (String s : ThaumcraftCapabilities.getKnowledge(player).getResearchList()) {
            ResearchEntry re = ThaumcraftCapabilities.knowsResearchStrict(player, s) ? ResearchCategories.getResearch(player, s) : null;
            if (re != null) {
                if (re.hasMeta(ResearchEntry.Meta.SPIKY)) {
                    tot += 0.5F;
                }

                if (re.hasMeta(ResearchEntry.Meta.HIDDEN)) {
                    tot += 0.1F;
                }
            }
        }

        return Math.min(15, Math.round(tot));
    }

    public static class CardChoice {
        public TheorycraftCard card;
        public String key;
        public boolean fromAid;
        public boolean selected;

        public CardChoice(String key, TheorycraftCard card, boolean aid, boolean selected) {
            this.key = key;
            this.card = card;
            this.fromAid = aid;
            this.selected = selected;
        }
    }
}
