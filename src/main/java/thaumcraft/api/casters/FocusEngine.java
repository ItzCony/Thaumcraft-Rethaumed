package thaumcraft.api.casters;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FocusEngine: knows all focus elements and runs what is made of them. */
public final class FocusEngine {
    private record Element(Supplier<? extends IFocusElement> maker, Identifier icon, int color) {}

    private static final Map<String, Element> ELEMENTS = new HashMap<>();
    /** Which casts hit whom of late: the same cast may hurt again at once. */
    private static final List<String> DAMAGE_RESIST_LIST = new ArrayList<>();

    public static void registerElement(Supplier<? extends IFocusElement> maker, Identifier icon, int color) {
        ELEMENTS.put(maker.get().getKey(), new Element(maker, icon, color));
    }

    /** A new one, null for an unknown key. */
    public static @Nullable IFocusElement getElement(String key) {
        Element element = ELEMENTS.get(key);
        return element == null ? null : element.maker().get();
    }

    /** The keys of all elements. */
    public static Set<String> getElements() {
        return ELEMENTS.keySet();
    }

    public static @Nullable Identifier getElementIcon(String key) {
        Element element = ELEMENTS.get(key);
        return element == null ? null : element.icon();
    }

    public static int getElementColor(String key) {
        return ELEMENTS.get(key).color();
    }

    public static boolean doesPackageContainElement(FocusPackage pack, String key) {
        return pack.nodes.stream().anyMatch(node -> node.getKey().equals(key));
    }

    public static void castFocusPackage(LivingEntity caster, FocusPackage pack) {
        castFocusPackage(caster, pack, false);
    }

    /** @param nocopy when the package is not used again */
    public static void castFocusPackage(LivingEntity caster, FocusPackage pack, boolean nocopy) {
        FocusPackage cast = nocopy ? pack : pack.copy(caster);
        cast.initialize(caster);
        cast.setUniqueID(UUID.randomUUID());
        for (FocusEffect effect : cast.getFocusEffects()) {
            effect.onCast(caster);
        }
        runFocusPackage(cast, null, null);
    }

    public static void runFocusPackage(FocusPackage pack, Trajectory @Nullable [] trajectories, HitResult @Nullable [] targets) {
        synchronized (pack.nodes) {
            if (!(pack.nodes.getFirst() instanceof FocusMediumRoot)) {
                pack.nodes.addFirst(new FocusMediumRoot(trajectories, targets));
            }
            for (int i = 0; i < pack.nodes.size(); i++) {
                pack.setExecutionIndex(i);
                if (pack.nodes.get(i) instanceof FocusPackage inner) {
                    runFocusPackage(inner, trajectories, targets);
                    return;
                }
                FocusNode node = (FocusNode) pack.nodes.get(i);
                if (i > 0 && node.getParent() == null && pack.nodes.get(i - 1) instanceof FocusNode previous) {
                    node.setParent(previous);
                }
                if (node.getPackage() == null) {
                    node.setPackage(pack);
                }
                pack.multiplyPower(node.getPowerMultiplier());
                switch (node) {
                    case FocusMedium medium -> {
                        if (trajectories != null) {
                            for (Trajectory trajectory : trajectories) {
                                medium.execute(trajectory);
                            }
                        }
                        if (medium.hasIntermediary()) {
                            return;
                        }
                    }
                    case FocusModSplit split -> {
                        for (FocusPackage part : split.getSplitPackages()) {
                            part.continues(pack);
                            split.setPackage(part);
                            split.execute();
                            runFocusPackage(part, split.supplyTrajectories(), split.supplyTargets());
                        }
                        return;
                    }
                    case FocusMod mod -> mod.execute();
                    case FocusEffect effect -> runEffect(pack, effect, trajectories, targets);
                    default -> {}
                }
                trajectories = node.supplyTrajectories();
                targets = node.supplyTargets();
            }
        }
    }

    private static void runEffect(FocusPackage pack, FocusEffect effect, Trajectory @Nullable [] trajectories, HitResult @Nullable [] targets) {
        for (int num = 0; targets != null && num < targets.length; num++) {
            if (targets[num] instanceof EntityHitResult hit) {
                String key = hit.getEntity().getId() + String.valueOf(pack.getUniqueID());
                if (DAMAGE_RESIST_LIST.contains(key) && hit.getEntity().invulnerableTime > 0) {
                    hit.getEntity().invulnerableTime = 0;
                } else {
                    if (DAMAGE_RESIST_LIST.size() > 10) {
                        DAMAGE_RESIST_LIST.removeFirst();
                    }
                    DAMAGE_RESIST_LIST.add(key);
                }
            }
            effect.execute(targets[num], trajectories == null ? null : trajectories[trajectories.length == targets.length ? num : 0],
                    pack.getPower(), num);
        }
    }

    private FocusEngine() {}
}
