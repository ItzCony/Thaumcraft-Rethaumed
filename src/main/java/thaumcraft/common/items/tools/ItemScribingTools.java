package thaumcraft.common.items.tools;

import net.minecraft.world.item.Item;
import thaumcraft.api.items.IScribeTools;

/** Port of 1.12.2 ItemScribingTools. Opens a research table when used on a wooden table. */
public class ItemScribingTools extends Item implements IScribeTools {
    public ItemScribingTools(Properties properties) {
        super(properties.durability(100));
    }
}
