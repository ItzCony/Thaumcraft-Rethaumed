package thaumcraft.api.capabilities;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Port of 1.12.2 IPlayerKnowledge / PlayerKnowledge: what a player has researched and observed. A data attachment of
 * the player that is synced to that player only; whoever changes it on the server calls {@code player.syncData}.
 */
public final class PlayerKnowledge {
    public enum KnowledgeType implements StringRepresentable {
        THEORY(32), OBSERVATION(16);

        public static final Codec<KnowledgeType> CODEC = StringRepresentable.fromEnum(KnowledgeType::values);
        /** Raw points that make one usable point. */
        public final int progression;

        KnowledgeType(int progression) {
            this.progression = progression;
        }

        @Override
        public String getSerializedName() {
            return this.name();
        }
    }

    /** Marks shown in the Thaumonomicon: PAGE = new page added, RESEARCH = newly discovered. */
    public enum ResearchFlag implements StringRepresentable {
        PAGE, RESEARCH;

        @Override
        public String getSerializedName() {
            return this.name();
        }
    }

    private static final Codec<Set<ResearchFlag>> FLAGS_CODEC = StringRepresentable.fromEnum(ResearchFlag::values)
            .listOf().xmap(l -> l.isEmpty() ? EnumSet.noneOf(ResearchFlag.class) : EnumSet.copyOf(l), List::copyOf);

    public static final MapCodec<PlayerKnowledge> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("research").forGetter(k -> k.research),
            Codec.unboundedMap(Codec.STRING, FLAGS_CODEC).fieldOf("flags").forGetter(k -> k.flags),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("knowledge").forGetter(k -> k.knowledge)
    ).apply(i, PlayerKnowledge::new));

    public static final StreamCodec<ByteBuf, PlayerKnowledge> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC.codec());

    /** Known research and its stage; 0 for research without stages and for research that was only just begun. */
    private final Map<String, Integer> research;
    private final Map<String, Set<ResearchFlag>> flags;
    private final Map<String, Integer> knowledge;

    public PlayerKnowledge() {
        this(Map.of(), Map.of(), Map.of());
    }

    private PlayerKnowledge(Map<String, Integer> research, Map<String, Set<ResearchFlag>> flags, Map<String, Integer> knowledge) {
        this.research = new LinkedHashMap<>(research);
        this.flags = new HashMap<>(flags);
        this.knowledge = new HashMap<>(knowledge);
    }

    /** {@code KEY} or {@code KEY@stage}. */
    public boolean isResearchKnown(String key) {
        if (key.isEmpty()) {
            return true;
        }
        int at = key.indexOf('@');
        if (at < 0) {
            return this.research.containsKey(key);
        }
        return this.getResearchStage(key.substring(0, at)) >= Math.max(0, Integer.parseInt(key.substring(at + 1)));
    }

    /** -1 when unknown. */
    public int getResearchStage(String key) {
        return this.research.getOrDefault(key, -1);
    }

    public boolean addResearch(String key) {
        return this.research.putIfAbsent(key, 0) == null;
    }

    public void setResearchStage(String key, int stage) {
        if (stage > 0) {
            this.research.computeIfPresent(key, (k, old) -> stage);
        }
    }

    public Set<String> getResearchList() {
        return Collections.unmodifiableSet(this.research.keySet());
    }

    public boolean hasResearchFlag(String key, ResearchFlag flag) {
        return this.flags.getOrDefault(key, Set.of()).contains(flag);
    }

    public void setResearchFlag(String key, ResearchFlag flag) {
        this.flags.computeIfAbsent(key, k -> EnumSet.noneOf(ResearchFlag.class)).add(flag);
    }

    /** For milestones that do not last, such as what was observed today. */
    public void removeResearch(String key) {
        this.research.remove(key);
        this.flags.remove(key);
    }

    public void clearResearchFlag(String key, ResearchFlag flag) {
        Set<ResearchFlag> set = this.flags.get(key);
        if (set != null && set.remove(flag) && set.isEmpty()) {
            this.flags.remove(key);
        }
    }

    /** Usable points in a category. */
    public int getKnowledge(KnowledgeType type, String category) {
        return this.getKnowledgeRaw(type, category) / type.progression;
    }

    public int getKnowledgeRaw(KnowledgeType type, String category) {
        return this.knowledge.getOrDefault(type.name() + "_" + category, 0);
    }

    /** Adds (or with a negative amount takes) raw points; false when there are not enough to take. */
    public boolean addKnowledge(KnowledgeType type, String category, int raw) {
        int sum = this.getKnowledgeRaw(type, category) + raw;
        if (sum < 0) {
            return false;
        }
        this.knowledge.put(type.name() + "_" + category, sum);
        return true;
    }
}
