package thaumcraft.common.golems;

import net.minecraft.world.item.Item;
import thaumcraft.api.golems.ISealDisplayer;

/** Port of 1.12.2 ItemGolemBell; the golem itself knows what to do with it. TODO(seals): what it does to seals. */
public class ItemGolemBell extends Item implements ISealDisplayer {
    public ItemGolemBell(Properties properties) {
        super(properties);
    }
}
