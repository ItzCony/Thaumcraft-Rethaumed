package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.common.items.casters.foci.FocusEffectAir;
import thaumcraft.common.items.casters.foci.FocusEffectBreak;
import thaumcraft.common.items.casters.foci.FocusEffectCurse;
import thaumcraft.common.items.casters.foci.FocusEffectEarth;
import thaumcraft.common.items.casters.foci.FocusEffectExchange;
import thaumcraft.common.items.casters.foci.FocusEffectFire;
import thaumcraft.common.items.casters.foci.FocusEffectFlux;
import thaumcraft.common.items.casters.foci.FocusEffectFrost;
import thaumcraft.common.items.casters.foci.FocusEffectHeal;
import thaumcraft.common.items.casters.foci.FocusEffectRift;
import thaumcraft.common.items.casters.foci.FocusMediumBolt;
import thaumcraft.common.items.casters.foci.FocusMediumCloud;
import thaumcraft.common.items.casters.foci.FocusMediumMine;
import thaumcraft.common.items.casters.foci.FocusMediumPlan;
import thaumcraft.common.items.casters.foci.FocusMediumProjectile;
import thaumcraft.common.items.casters.foci.FocusMediumSpellBat;
import thaumcraft.common.items.casters.foci.FocusMediumTouch;
import thaumcraft.common.items.casters.foci.FocusModScatter;
import thaumcraft.common.items.casters.foci.FocusModSplitTarget;
import thaumcraft.common.items.casters.foci.FocusModSplitTrajectory;

/** The focus elements that 1.12.2 ConfigItems registered. */
public final class ModFoci {
    public static void register() {
        register(FocusMediumRoot::new, "root", 10066329);
        register(FocusMediumTouch::new, "touch", 11371909);
        register(FocusMediumBolt::new, "bolt", 11377029);
        register(FocusMediumProjectile::new, "projectile", 11382149);
        register(FocusEffectFire::new, "fire", 16734721);
        register(FocusEffectFrost::new, "frost", 14811135);
        register(FocusEffectAir::new, "air", 16777086);
        register(FocusEffectEarth::new, "earth", 5685248);
        register(FocusEffectFlux::new, "flux", 8388736);
        register(FocusEffectBreak::new, "break", 9063176);
        register(FocusEffectCurse::new, "curse", 6946821);
        register(FocusEffectHeal::new, "heal", 14548997);
        register(FocusModScatter::new, "scatter", 10066329);
        register(FocusModSplitTarget::new, "split_target", 10066329);
        register(FocusModSplitTrajectory::new, "split_trajectory", 10066329);
        register(FocusMediumCloud::new, "cloud", 10071429);
        register(FocusMediumMine::new, "mine", 8760709);
        register(FocusMediumPlan::new, "plan", 8760728);
        register(FocusMediumSpellBat::new, "spellbat", 8760748);
        register(FocusEffectRift::new, "rift", 3084645);
        register(FocusEffectExchange::new, "exchange", 5735255);
    }

    private static void register(Supplier<? extends IFocusElement> maker, String icon, int color) {
        FocusEngine.registerElement(maker, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/foci/" + icon + ".png"), color);
    }

    private ModFoci() {}
}
