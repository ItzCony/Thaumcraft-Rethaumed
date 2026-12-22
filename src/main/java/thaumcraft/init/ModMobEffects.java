package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.potions.PotionFluxTaint;

/** Port of the 1.12.2 potions (Registrar.registerPotions), the ones used so far. */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Thaumcraft.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> FLUX_TAINT = MOB_EFFECTS.register("flux_taint", PotionFluxTaint::new);
    /** "Flux Flu". TODO(casters): makes casting cost more vis; it does nothing on its own, as in 1.12. */
    public static final DeferredHolder<MobEffect, MobEffect> VIS_EXHAUST = MOB_EFFECTS.register("vis_exhaust",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 6702199) {});

    private ModMobEffects() {}
}
