package thaumcraft.api.golems.parts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;

/** Port of 1.12.2 GolemLeg. */
public class GolemLeg extends GolemPart<GolemLeg.ILegFunction> {
    private static final List<GolemLeg> LEGS = new ArrayList<>();

    public GolemLeg(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, EnumGolemTrait... traits) {
        this(key, research, icon, model, components, null, traits);
    }

    public GolemLeg(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, @Nullable ILegFunction function, EnumGolemTrait... traits) {
        super("leg", key, research, icon, model, components, function, traits);
    }

    public static void register(GolemLeg part) {
        add(LEGS, part);
    }

    public static List<GolemLeg> getLegs() {
        return Collections.unmodifiableList(LEGS);
    }

    public interface ILegFunction extends IGenericFunction {}
}
