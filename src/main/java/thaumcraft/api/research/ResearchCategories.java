package thaumcraft.api.research;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.Registry;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 ResearchCategories. The tabs are registered in code, the entries come from the datapack registry. */
public final class ResearchCategories {
    public static final Map<String, ResearchCategory> CATEGORIES = new LinkedHashMap<>();
    /** Entries by key; the integrated server and its client have a registry each. */
    private static final Map<Registry<ResearchEntry>, Map<String, ResearchEntry>> BY_KEY = new WeakHashMap<>();

    public static void register(ResearchCategory category) {
        CATEGORIES.put(category.key(), category);
    }

    public static @Nullable ResearchEntry getResearch(Player player, String key) {
        return byKey(player).get(key);
    }

    public static Collection<ResearchEntry> getResearch(Player player) {
        return byKey(player).values();
    }

    private static synchronized Map<String, ResearchEntry> byKey(Player player) {
        return BY_KEY.computeIfAbsent(player.registryAccess().lookupOrThrow(ResearchEntry.REGISTRY), registry -> {
            Map<String, ResearchEntry> map = new LinkedHashMap<>();
            registry.forEach(entry -> map.put(entry.key(), entry));
            return map;
        });
    }

    private ResearchCategories() {}
}
