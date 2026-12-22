package thaumcraft.api.items;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** A block or block entity that shows some lines of text to who looks at it with goggles. */
public interface IGogglesDisplayExtended {
    List<Component> getIGogglesText();

    default Vec3 getIGogglesTextOffset() {
        return Vec3.ZERO;
    }
}
