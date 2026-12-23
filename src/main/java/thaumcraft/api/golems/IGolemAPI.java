package thaumcraft.api.golems;

import java.util.List;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of 1.12.2 IGolemAPI. */
public interface IGolemAPI {
    PathfinderMob getGolemEntity();

    IGolemProperties getProperties();

    void setProperties(IGolemProperties properties);

    Level getGolemWorld();

    /** @return what did not fit */
    ItemStack holdItem(ItemStack stack);

    /** @param stack what to let go of and how much, empty for anything */
    ItemStack dropItem(ItemStack stack);

    int canCarryAmount(ItemStack stack);

    /** @param partial whether a part of the stack is enough */
    boolean canCarry(ItemStack stack, boolean partial);

    boolean isCarrying(ItemStack stack);

    List<ItemStack> getCarrying();

    void addRankXp(int xp);

    /** 0 for none, otherwise one more than the id of the dye. */
    byte getGolemColor();

    void swingArm();

    boolean isInCombat();
}
