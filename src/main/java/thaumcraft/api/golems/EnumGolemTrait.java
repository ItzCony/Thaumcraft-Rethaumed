package thaumcraft.api.golems;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 EnumGolemTrait: what a part of a golem makes it good or bad at. */
public enum EnumGolemTrait {
    SMART,
    DEFT,
    CLUMSY,
    FIGHTER,
    WHEELED,
    FLYER,
    CLIMBER,
    HEAVY,
    LIGHT,
    FRAGILE,
    REPAIR,
    SCOUT,
    ARMORED,
    BRUTAL,
    FIREPROOF,
    BREAKER,
    HAULER,
    RANGED,
    BLASTPROOF;

    static {
        oppose(CLUMSY, DEFT);
        oppose(HEAVY, LIGHT);
        oppose(FRAGILE, ARMORED);
    }

    public final Identifier icon;
    /** Two opposite traits cancel each other. */
    public @Nullable EnumGolemTrait opposite;

    EnumGolemTrait() {
        this.icon = Identifier.fromNamespaceAndPath("thaumcraft", "textures/misc/golem/tag_" + this.key() + ".png");
    }

    private static void oppose(EnumGolemTrait one, EnumGolemTrait other) {
        one.opposite = other;
        other.opposite = one;
    }

    private String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public Component getLocalizedName() {
        return Component.translatable("golem.trait." + this.key());
    }

    public Component getLocalizedDescription() {
        return Component.translatable("golem.trait.text." + this.key());
    }
}
