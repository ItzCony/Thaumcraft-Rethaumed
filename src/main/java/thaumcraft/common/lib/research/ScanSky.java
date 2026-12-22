package thaumcraft.common.lib.research;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.api.research.IScanThing;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 ScanSky: notes on the sun, the moon and the four quarters of the night sky, each once a day. */
public class ScanSky implements IScanThing {
    private static final String PREFIX = "CEL_";
    private static final int TICKS_PER_DAY = 24000;

    /** No research of its own: {@link #onSuccess} does it all, message included. */
    @Override
    public List<String> getResearchKeys(Player player, @Nullable Object obj) {
        return obj == null && target(player) != null ? List.of("") : List.of();
    }

    @Override
    public void onSuccess(Player player, @Nullable Object obj) {
        ServerPlayer observer = (ServerPlayer) player;
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        String target = target(player);
        String today = PREFIX + player.level().getGameTime() / TICKS_PER_DAY + "_";
        if (knowledge.isResearchKnown(today + target)) {
            player.sendOverlayMessage(Component.translatable("tc.celestial.fail.1"));
            return;
        }
        List.copyOf(knowledge.getResearchList()).stream()
                .filter(key -> key.startsWith(PREFIX) && !key.startsWith(today)).forEach(knowledge::removeResearch);
        if (player.getInventory().contains(stack -> stack.getItem() instanceof IScribeTools)
                && player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.PAPER), 1, player.inventoryMenu.getCraftSlots()) > 0) {
            player.getInventory().placeItemBackInInventory(ModItems.CELESTIAL_NOTES.get(target).toStack());
            ResearchManager.addResearch(observer, today + target);
        } else {
            player.sendOverlayMessage(Component.translatable("tc.celestial.fail.2"));
        }
    }

    /** The variant of the notes for what the player looks at; null when it is not worth noting. */
    private static @Nullable String target(Player player) {
        Level level = player.level();
        if (player.getXRot() > 0.0F || level.dimension() != Level.OVERWORLD || !level.canSeeSky(player.blockPosition().above())
                || !ThaumcraftCapabilities.knowsResearchStrict(player, "CELESTIALSCANNING")) {
            return null;
        }
        var sky = level.environmentAttributes();
        // 0 is the eastern horizon, 90 straight up, 180 the western horizon; the moon is on the other side of the sun
        int angle = Mth.positiveModulo((int) sky.getValue(EnvironmentAttributes.SUN_ANGLE, player.blockPosition()).floatValue() + 90, 360);
        boolean night = angle > 180;
        if (night) {
            angle -= 180;
        }
        float yaw = Mth.wrapDegrees(player.getYRot() + (angle > 90 ? -90.0F : 90.0F));
        int height = angle > 90 ? 180 - angle : angle;
        if (Math.abs(yaw) < 10.0F && Math.abs(height + player.getXRot()) < 7.0F) {
            return night ? "moon_" + (1 + sky.getValue(EnvironmentAttributes.MOON_PHASE, player.blockPosition()).index()) : "sun";
        }
        return night ? "stars_" + (player.getDirection().get3DDataValue() - 1) : null;
    }
}
