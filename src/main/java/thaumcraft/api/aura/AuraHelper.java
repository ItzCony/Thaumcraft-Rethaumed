package thaumcraft.api.aura;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.lib.network.fx.PollutePayload;
import thaumcraft.common.world.aura.AuraHandler;

/**
 * Public aura API (1.12.2 thaumcraft.api.aura.AuraHelper). 1.12 went through an internal-method
 * indirection so the API jar could be shipped alone; this port calls the handler directly.
 */
public final class AuraHelper {
    /** Removes up to {@code amount} vis from the aura at pos and returns how much was removed. */
    public static float drainVis(Level level, BlockPos pos, float amount, boolean simulate) {
        return AuraHandler.drainVis(level, pos, amount, simulate);
    }

    public static float drainFlux(Level level, BlockPos pos, float amount, boolean simulate) {
        return AuraHandler.drainFlux(level, pos, amount, simulate);
    }

    public static void addVis(Level level, BlockPos pos, float amount) {
        AuraHandler.addVis(level, pos, amount);
    }

    public static float getVis(Level level, BlockPos pos) {
        return AuraHandler.getVis(level, pos);
    }

    /** Adds flux to the aura at pos. */
    public static void polluteAura(Level level, BlockPos pos, float amount, boolean showEffect) {
        if (level instanceof ServerLevel server) {
            AuraHandler.addFlux(level, pos, amount);
            if (showEffect && amount > 0.0F) {
                PacketDistributor.sendToPlayersNear(server, null, pos.getX(), pos.getY(), pos.getZ(), 32.0, new PollutePayload(pos, amount));
            }
        }
    }

    public static float getFlux(Level level, BlockPos pos) {
        return AuraHandler.getFlux(level, pos);
    }

    public static int getAuraBase(Level level, BlockPos pos) {
        return AuraHandler.getAuraBase(level, pos);
    }

    /** Whether little vis is left here and the player, or nobody in particular, knows to leave it alone. */
    public static boolean shouldPreserveAura(Level level, @Nullable Player player, BlockPos pos) {
        return AuraHandler.shouldPreserveAura(level, player, pos);
    }

    private AuraHelper() {}
}
