package thaumcraft.api.golems.parts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;

/** Port of 1.12.2 GolemHead. */
public class GolemHead extends GolemPart<GolemHead.IHeadFunction> {
    private static final List<GolemHead> HEADS = new ArrayList<>();

    public GolemHead(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, EnumGolemTrait... traits) {
        this(key, research, icon, model, components, null, traits);
    }

    public GolemHead(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, @Nullable IHeadFunction function, EnumGolemTrait... traits) {
        super("head", key, research, icon, model, components, function, traits);
    }

    public static void register(GolemHead part) {
        add(HEADS, part);
    }

    public static List<GolemHead> getHeads() {
        return Collections.unmodifiableList(HEADS);
    }

    public interface IHeadFunction extends IGenericFunction {}
}
