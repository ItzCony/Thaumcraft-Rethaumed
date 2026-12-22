package thaumcraft.api.research;

import java.util.List;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;

/**
 * Port of 1.12.2 ResearchEntry and its JSON format ({@code data/<ns>/thaumcraft/research/<name>.json}). The entries are
 * a datapack registry, so the server's set reaches the clients on login.
 *
 * @param key      the identifier used by recipes and other research, upper case as in 1.12
 * @param icons    textures ({@code ns:textures/x.png}), focus elements ({@code focus:key}) or {@link ItemRef}s, cycled once a second
 * @param parents  research needed to begin; {@code ~} in front hides the line, {@code KEY@2} asks for a stage
 * @param siblings research that is completed along with this one
 */
public record ResearchEntry(String key, String name, String category, int column, int row, List<String> icons,
                            List<String> parents, List<String> siblings, List<Meta> meta, List<Knowledge> rewardKnowledge,
                            List<Stage> stages, List<Addendum> addenda) {
    public static final ResourceKey<Registry<ResearchEntry>> REGISTRY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "research"));

    private static final Codec<List<String>> STRINGS = Codec.STRING.listOf();
    private static final Codec<List<List<Identifier>>> RECIPES = Codec.either(Identifier.CODEC, Identifier.CODEC.listOf())
            .xmap(e -> e.map(List::of, l -> l), l -> l.size() == 1 ? Either.<Identifier, List<Identifier>>left(l.getFirst()) : Either.<Identifier, List<Identifier>>right(l))
            .listOf();
    private static final Codec<List<Integer>> LOCATION = Codec.INT.listOf(2, 2);

    public static final Codec<ResearchEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("key").forGetter(ResearchEntry::key),
            Codec.STRING.fieldOf("name").forGetter(ResearchEntry::name),
            Codec.STRING.fieldOf("category").forGetter(ResearchEntry::category),
            LOCATION.fieldOf("location").forGetter(e -> List.of(e.column, e.row)),
            STRINGS.fieldOf("icons").forGetter(ResearchEntry::icons),
            STRINGS.optionalFieldOf("parents", List.of()).forGetter(ResearchEntry::parents),
            STRINGS.optionalFieldOf("siblings", List.of()).forGetter(ResearchEntry::siblings),
            Meta.CODEC.listOf().optionalFieldOf("meta", List.of()).forGetter(ResearchEntry::meta),
            Knowledge.CODEC.listOf().optionalFieldOf("reward_knowledge", List.of()).forGetter(ResearchEntry::rewardKnowledge),
            Stage.CODEC.listOf().optionalFieldOf("stages", List.of()).forGetter(ResearchEntry::stages),
            Addendum.CODEC.listOf().optionalFieldOf("addenda", List.of()).forGetter(ResearchEntry::addenda)
    ).apply(i, (key, name, category, location, icons, parents, siblings, meta, reward, stages, addenda) -> new ResearchEntry(
            key, name, category, location.get(0), location.get(1), icons, parents, siblings, meta, reward, stages, addenda)));

    public Component getLocalizedName() {
        return Component.translatable(this.name);
    }

    public boolean hasMeta(Meta m) {
        return this.meta.contains(m);
    }

    /** The parents without the {@code ~} that hides their line. */
    public List<String> parentsStripped() {
        return this.parents.stream().map(p -> p.startsWith("~") ? p.substring(1) : p).toList();
    }

    /** {@code ~KEY@2} to {@code KEY}. */
    public static String cleanKey(String key) {
        String k = key.startsWith("~") ? key.substring(1) : key;
        return k.contains("@") ? k.substring(0, k.indexOf('@')) : k;
    }

    /** ROUND, SPIKY and HEX are frame shapes, REVERSE bends the lines the other way, HIDDEN stays out of sight until it can be begun. */
    public enum Meta implements StringRepresentable {
        ROUND, SPIKY, REVERSE, HIDDEN, AUTOUNLOCK, HEX;

        public static final Codec<Meta> CODEC = StringRepresentable.fromEnum(Meta::values);

        @Override
        public String getSerializedName() {
            return this.name();
        }
    }

    /** {@code TYPE;CATEGORY;amount}. */
    public record Knowledge(KnowledgeType type, String category, int amount) {
        public static final Codec<Knowledge> CODEC = Codec.STRING.comapFlatMap(s -> {
            String[] part = s.split(";");
            try {
                return DataResult.success(new Knowledge(KnowledgeType.valueOf(part[0]), part[1], Integer.parseInt(part[2])));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                return DataResult.error(() -> "Not TYPE;CATEGORY;amount: " + s);
            }
        }, k -> k.type + ";" + k.category + ";" + k.amount);
    }

    /**
     * One step of the research: its text and what the player needs before the next one.
     *
     * @param recipes           bookmarks, each a recipe or a group of recipes shown together
     * @param requiredItems     handed in and used up
     * @param requiredCraft     {@link ItemRef}s the player has to craft while the stage is open (or did before)
     * @param requiredResearch  other research, scans ({@code !aer}) or milestones ({@code m_deepdown})
     * @param requiredKnowledge observations and theories, used up
     */
    public record Stage(String text, List<List<Identifier>> recipes, List<SizedIngredient> requiredItems, List<String> requiredCraft,
                        List<Knowledge> requiredKnowledge, List<String> requiredResearch, int warp) {
        public static final Codec<Stage> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("text").forGetter(Stage::text),
                RECIPES.optionalFieldOf("recipes", List.of()).forGetter(Stage::recipes),
                SizedIngredient.NESTED_CODEC.listOf().optionalFieldOf("required_item", List.of()).forGetter(Stage::requiredItems),
                STRINGS.optionalFieldOf("required_craft", List.of()).forGetter(Stage::requiredCraft),
                Knowledge.CODEC.listOf().optionalFieldOf("required_knowledge", List.of()).forGetter(Stage::requiredKnowledge),
                STRINGS.optionalFieldOf("required_research", List.of()).forGetter(Stage::requiredResearch),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("warp", 0).forGetter(Stage::warp)
        ).apply(i, Stage::new));

        public boolean hasRequirements() {
            return !(this.requiredItems.isEmpty() && this.requiredCraft.isEmpty()
                    && this.requiredKnowledge.isEmpty() && this.requiredResearch.isEmpty());
        }
    }

    /** Pages added to a finished entry once other research is known. */
    public record Addendum(String text, List<List<Identifier>> recipes, List<String> requiredResearch) {
        public static final Codec<Addendum> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("text").forGetter(Addendum::text),
                RECIPES.optionalFieldOf("recipes", List.of()).forGetter(Addendum::recipes),
                STRINGS.optionalFieldOf("required_research", List.of()).forGetter(Addendum::requiredResearch)
        ).apply(i, Addendum::new));
    }
}
