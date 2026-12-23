package thaumcraft.api.golems.parts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;

/** Port of 1.12.2 GolemArm. */
public class GolemArm extends GolemPart<GolemArm.IArmFunction> {
    private static final List<GolemArm> ARMS = new ArrayList<>();

    public GolemArm(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, EnumGolemTrait... traits) {
        this(key, research, icon, model, components, null, traits);
    }

    public GolemArm(String key, List<String> research, Identifier icon, @Nullable PartModel model,
            List<Function<GolemMaterial, ItemStack>> components, @Nullable IArmFunction function, EnumGolemTrait... traits) {
        super("arm", key, research, icon, model, components, function, traits);
    }

    public static void register(GolemArm part) {
        add(ARMS, part);
    }

    public static List<GolemArm> getArms() {
        return Collections.unmodifiableList(ARMS);
    }

    public interface IArmFunction extends IGenericFunction {
        void onMeleeAttack(IGolemAPI golem, Entity target);

        void onRangedAttack(IGolemAPI golem, LivingEntity target, float range);

        /** @return null if these arms do not shoot */
        <T extends Mob & RangedAttackMob> @Nullable Goal getRangedAttackAI(T golem);
    }
}
