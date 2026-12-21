package thaumcraft.common.world.aura;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import thaumcraft.Thaumcraft;

/** 1.12 ChunkEvents (aura part) + ServerEvents aura thread start/stop. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class AuraEvents {
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) AuraHandler.onChunkLoad(level, event.getChunk());
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) AuraHandler.onChunkUnload(level, event.getChunk());
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) AuraHandler.onLevelUnload(level);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % AuraTicker.INTERVAL_TICKS == 0) {
            AuraTicker.tick(level);
        }
    }
}
