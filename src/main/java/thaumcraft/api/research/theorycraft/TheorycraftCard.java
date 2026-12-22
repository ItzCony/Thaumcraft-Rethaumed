package thaumcraft.api.research.theorycraft;

import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 TheorycraftCard: what the player may do at the research table. Cards are made with their constructor
 * without parameters, which must be public.
 */
public abstract class TheorycraftCard {
    private long seed = -1L;

    /** Whatever is random about the card should come from this, so that it stays the same. */
    public long getSeed() {
        if (this.seed < 0L) {
            this.setSeed(System.nanoTime());
        }
        return this.seed;
    }

    /** Called when the card is drawn; returns false when it makes no sense now. */
    public boolean initialize(Player player, ResearchTableData data) {
        return true;
    }

    /** Only drawn when an {@link ITheorycraftAid} offers it. */
    public boolean isAidOnly() {
        return false;
    }

    /** Negative when the card gives inspiration back. */
    public abstract int getInspirationCost();

    /** The card is only drawn when the player has access to the category. */
    public @Nullable String getResearchCategory() {
        return null;
    }

    public abstract String getLocalizedName();

    public abstract String getLocalizedText();

    /** What the player must carry; an empty stack shows as unknown. */
    public ItemStack @Nullable [] getRequiredItems() {
        return null;
    }

    /** Which of the required items are used up. */
    public boolean @Nullable [] getRequiredItemsConsumed() {
        ItemStack[] items = this.getRequiredItems();
        return items == null ? null : new boolean[items.length];
    }

    /** The player chose the card; returns false when it could not be played after all. */
    public abstract boolean activate(ServerPlayer player, ResearchTableData data);

    public void setSeed(long seed) {
        this.seed = Math.abs(seed);
    }

    public void serialize(ValueOutput nbt) {
        nbt.putLong("seed", this.seed);
    }

    public void deserialize(ValueInput nbt) {
        this.seed = nbt.getLongOr("seed", 0L);
    }

    /** 1.12 getUnformattedText of a translation. The formatting codes inside the arguments stay. */
    protected static String unformatted(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** 1.12 getFormattedText of a translation: the same, but every piece of the text ends with a reset. */
    protected static String formatted(String key, Object... args) {
        StringBuilder out = new StringBuilder();
        Component.translatable(key, args).visit(piece -> {
            out.append(piece).append(ChatFormatting.RESET);
            return Optional.empty();
        });
        return out.toString();
    }
}
