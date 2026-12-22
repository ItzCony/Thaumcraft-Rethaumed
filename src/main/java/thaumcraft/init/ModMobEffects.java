package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.potions.PotionFluxTaint;
import thaumcraft.common.lib.potions.WarpPotion;

/** Port of the 1.12.2 potions (Registrar.registerPotions). */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Thaumcraft.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> FLUX_TAINT = MOB_EFFECTS.register("flux_taint", PotionFluxTaint::new);
    /** "Flux Flu". TODO(casters): makes casting cost more vis; it does nothing on its own, as in 1.12. */
    public static final DeferredHolder<MobEffect, MobEffect> VIS_EXHAUST = plain("vis_exhaust", MobEffectCategory.HARMFUL, 6702199);
    /** "Flux Phage". TODO(casters): makes casting cost more vis as well. */
    public static final DeferredHolder<MobEffect, MobEffect> INFECTIOUS_VIS_EXHAUST =
            MOB_EFFECTS.register("infectious_vis_exhaust", () -> new WarpPotion(6706551, 40, WarpPotion::infectiousVisExhaust));
    public static final DeferredHolder<MobEffect, MobEffect> UNNATURAL_HUNGER =
            MOB_EFFECTS.register("unnatural_hunger", () -> new WarpPotion(4482611, 1, WarpPotion::unnaturalHunger));
    /** No warp events while it lasts. TODO(fluids): comes from bathing in purifying fluid. */
    public static final DeferredHolder<MobEffect, MobEffect> WARP_WARD = plain("warp_ward", MobEffectCategory.BENEFICIAL, 14742263);
    /** See WarpEvents.checkDeathGaze. */
    public static final DeferredHolder<MobEffect, MobEffect> DEATH_GAZE = plain("death_gaze", MobEffectCategory.HARMFUL, 6702131);
    /** Does its work on the client: see WarpVision. */
    public static final DeferredHolder<MobEffect, MobEffect> BLURRED_VISION = plain("blurred_vision", MobEffectCategory.HARMFUL, 8421504);
    public static final DeferredHolder<MobEffect, MobEffect> SUN_SCORNED =
            MOB_EFFECTS.register("sun_scorned", () -> new WarpPotion(16308330, 40, WarpPotion::sunScorned));
    public static final DeferredHolder<MobEffect, MobEffect> THAUMARHIA =
            MOB_EFFECTS.register("thaumarhia", () -> new WarpPotion(6702199, 20, WarpPotion::thaumarhia));

    private static DeferredHolder<MobEffect, MobEffect> plain(String name, MobEffectCategory category, int color) {
        return MOB_EFFECTS.register(name, () -> new MobEffect(category, color) {});
    }

    private ModMobEffects() {}
}
