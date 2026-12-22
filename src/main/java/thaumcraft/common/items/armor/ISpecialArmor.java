package thaumcraft.common.items.armor;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * What Forge 1.12 knew as ISpecialArmor: it takes a share of what hits a player, before the armor points count.
 * Damage that goes past armor goes past this as well. See {@link thaumcraft.common.lib.events.SpecialArmorEvents}.
 */
public interface ISpecialArmor {
    /**
     * @param first whether it takes its share before the pieces that do not
     * @param ratio the part of the damage, up to 1
     */
    record Share(boolean first, double ratio) {}

    Share getShare(DamageSource source);

    /** What this piece adds to the armor points when the player is hit. */
    default int getExtraArmor(Player player) {
        return 0;
    }

    /** What this piece adds to the armor toughness when the player is hit. */
    default int getExtraToughness(Player player) {
        return 0;
    }

    /** What this piece adds to the armor bar. */
    int getArmorDisplay(Player player);
}
