package thaumcraft.common.lib.events;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 WarpEvents and InternalMethodHandler.addWarpToPlayer.
 * TODO(warp): what warp does to a player (hallucinations, potions, spiders, guardians) needs its mobs and potions first.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class WarpEvents {
    private static final int INTERVAL = 2000;

    /** Temporary warp fades a point at a time. */
    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount > 0 && player.tickCount % INTERVAL == 0) {
            addWarp(player, WarpType.TEMPORARY, -1);
        }
    }

    public static void addWarp(ServerPlayer player, WarpType type, int amount) {
        player.setData(ModAttachments.WARP, player.getData(ModAttachments.WARP).add(type, amount));
        if (amount <= 0) {
            return;
        }
        player.sendOverlayMessage(Component.translatable(type.message));
        if (type != WarpType.TEMPORARY) {
            // only this player hears the whispers
            player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.WHISPERS.get()),
                    SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 0.5F, 1.0F, player.getRandom().nextLong()));
            if (ThaumcraftCapabilities.knowsResearchStrict(player, "FIRSTSTEPS")
                    && ResearchManager.completeResearch(player, "WARP")) {
                ResearchManager.purpleMessage(player, "research.WARP.warn");
            }
        }
    }

    private WarpEvents() {}
}
