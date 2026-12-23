package thaumcraft.api.research;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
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

    public static Collection<ResearchEntry> getResearch(RegistryAccess registries) {
        return byKey(registries).values();
    }

    /** Puts these in the place of what the registry holds, on the side the registries belong to. */
    public static synchronized void replaceResearch(RegistryAccess registries, Iterable<ResearchEntry> entries) {
        BY_KEY.put(registries.lookupOrThrow(ResearchEntry.REGISTRY), map(entries));
    }

    /** @return whether it is no longer what the registry holds, which is all that a joining client gets */
    public static boolean isReplaced(RegistryAccess registries) {
        Registry<ResearchEntry> registry = registries.lookupOrThrow(ResearchEntry.REGISTRY);
        Collection<ResearchEntry> entries = getResearch(registries);
        return entries.size() != registry.size() || !entries.stream().allMatch(entry -> registry.getKey(entry) != null);
    }

    private static Map<String, ResearchEntry> byKey(Player player) {
        return byKey(player.registryAccess());
    }

    private static synchronized Map<String, ResearchEntry> byKey(RegistryAccess registries) {
        return BY_KEY.computeIfAbsent(registries.lookupOrThrow(ResearchEntry.REGISTRY), ResearchCategories::map);
    }

    private static Map<String, ResearchEntry> map(Iterable<ResearchEntry> entries) {
        Map<String, ResearchEntry> map = new LinkedHashMap<>();
        entries.forEach(entry -> map.put(entry.key(), entry));
        return map;
    }

    private ResearchCategories() {}
}
