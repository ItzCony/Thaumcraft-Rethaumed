package thaumcraft.api.casters;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Port of 1.12.2 CasterTriggerRegistry: what else happens when a block is clicked with a gauntlet. Only for addons. */
public final class CasterTriggerRegistry {
    private static final String DEFAULT = "default";
    private static final Map<String, Map<BlockState, List<Trigger>>> TRIGGERS = new ConcurrentHashMap<>();

    private record Trigger(ICasterTriggerManager manager, int event) {}

    public static void registerWandBlockTrigger(ICasterTriggerManager manager, int event, BlockState state, String modid) {
        TRIGGERS.computeIfAbsent(modid, id -> new ConcurrentHashMap<>())
                .computeIfAbsent(state, s -> new CopyOnWriteArrayList<>()).add(new Trigger(manager, event));
    }

    public static void registerCasterBlockTrigger(ICasterTriggerManager manager, int event, BlockState state) {
        registerWandBlockTrigger(manager, event, state, DEFAULT);
    }

    public static boolean hasTrigger(BlockState state) {
        return TRIGGERS.keySet().stream().anyMatch(modid -> hasTrigger(state, modid));
    }

    public static boolean hasTrigger(BlockState state, String modid) {
        return TRIGGERS.getOrDefault(modid, Map.of()).containsKey(state);
    }

    /** Stops at the first one that did something. */
    public static boolean performTrigger(Level level, ItemStack casterStack, Player player, BlockPos pos, Direction side, BlockState state) {
        return TRIGGERS.keySet().stream().anyMatch(modid -> performTrigger(level, casterStack, player, pos, side, state, modid));
    }

    public static boolean performTrigger(Level level, ItemStack casterStack, Player player, BlockPos pos, Direction side, BlockState state,
            String modid) {
        return TRIGGERS.getOrDefault(modid, Map.of()).getOrDefault(state, List.of()).stream()
                .anyMatch(trigger -> trigger.manager().performTrigger(level, casterStack, player, pos, side, trigger.event()));
    }

    private CasterTriggerRegistry() {}
}
