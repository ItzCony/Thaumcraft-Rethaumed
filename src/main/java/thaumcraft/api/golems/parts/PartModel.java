package thaumcraft.api.golems.parts;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 PartModel. How some of them move is in RenderThaumcraftGolem, for the server knows nothing of it.
 *
 * @param texture null if all of the model has the look of the material
 */
public record PartModel(Identifier objModel, @Nullable Identifier texture, EnumAttachPoint attachPoint) {
    public static boolean useMaterialTextureForObjectPart(String partName) {
        return partName.startsWith("bm");
    }

    public enum EnumAttachPoint {
        ARMS, LEGS, BODY, HEAD
    }
}
