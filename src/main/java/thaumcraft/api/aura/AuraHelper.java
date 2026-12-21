package thaumcraft.api.aura;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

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

    /** Adds flux to the aura at pos. TODO(fx): 1.12 also sent the pollution particle packet when showEffect. */
    public static void polluteAura(Level level, BlockPos pos, float amount, boolean showEffect) {
        if (!level.isClientSide()) AuraHandler.addFlux(level, pos, amount);
    }

    public static float getFlux(Level level, BlockPos pos) {
        return AuraHandler.getFlux(level, pos);
    }

    public static int getAuraBase(Level level, BlockPos pos) {
        return AuraHandler.getAuraBase(level, pos);
    }

    private AuraHelper() {}
}
