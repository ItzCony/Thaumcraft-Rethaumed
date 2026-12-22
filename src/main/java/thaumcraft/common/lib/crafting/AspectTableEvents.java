package thaumcraft.common.lib.crafting;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.network.SyncAspectsPayload;
import net.minecraft.world.item.crafting.RecipeType;
import thaumcraft.init.ModRecipes;

/** Keeps the item aspect table in step with the server's recipes / data maps and the clients in step with the server. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class AspectTableEvents {
    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        rebuild(event.getServer());
    }

    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        // for the recipe pages of the Thaumonomicon
        event.sendRecipes(RecipeType.CRAFTING, ModRecipes.ARCANE_TYPE.get(), ModRecipes.CRUCIBLE_TYPE.get(), ModRecipes.INFUSION_TYPE.get());
        if (event.getPlayer() == null) {
            // /reload: recipes and data maps may have changed
            rebuild(event.getPlayerList().getServer());
        }
        SyncAspectsPayload payload = new SyncAspectsPayload(ThaumcraftCraftingManager.objectTags());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        ThaumcraftCraftingManager.clear();
    }

    private static void rebuild(MinecraftServer server) {
        ThaumcraftCraftingManager.rebuild(server.getRecipeManager().recipeMap(), server.potionBrewing());
    }

    private AspectTableEvents() {}
}
