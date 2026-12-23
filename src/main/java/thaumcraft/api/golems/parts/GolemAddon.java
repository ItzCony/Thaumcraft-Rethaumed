package thaumcraft.api.golems.parts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;

/** Port of 1.12.2 GolemAddon. */
public class GolemAddon extends GolemPart<GolemAddon.IAddonFunction> {
    private static final List<GolemAddon> ADDONS = new ArrayList<>();

    public GolemAddon(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, EnumGolemTrait... traits) {
        this(key, research, icon, model, components, null, traits);
    }

    public GolemAddon(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, @Nullable IAddonFunction function, EnumGolemTrait... traits) {
        super("addon", key, research, icon, model, components, function, traits);
    }

    public static void register(GolemAddon part) {
        add(ADDONS, part);
    }

    public static List<GolemAddon> getAddons() {
        return Collections.unmodifiableList(ADDONS);
    }

    public interface IAddonFunction extends IGenericFunction {}
}
