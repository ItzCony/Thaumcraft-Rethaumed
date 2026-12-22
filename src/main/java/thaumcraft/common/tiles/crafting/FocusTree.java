package thaumcraft.common.tiles.crafting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.NodeSetting;

/**
 * The plan of a focus: elements that begin with the caster and split where a split is. 1.12 kept it as a map of the
 * focal manipulator that its GUI worked on; here it is a class of its own, so that the server can check what the GUI sends.
 */
public class FocusTree {
    private static final String ROOT = new FocusMediumRoot().getKey();
    /** More than the most complex focus could use. */
    public static final int MAX_NODES = 127;

    /** By id, and the caster is 0. The order decides which elements of a kind are the cheap ones. */
    public final Map<Integer, FocusElementNode> nodes = new TreeMap<>();
    private int nextId;

    /** What a focus of this plan takes. */
    public record Cost(int complexity, AspectList crystals, boolean unfinished) {
        public int vis(int maxComplexity) {
            return this.complexity * 10 + maxComplexity / 5;
        }

        public int levels() {
            return (int) Math.max(1L, Math.round(Math.sqrt(this.complexity)));
        }
    }

    public boolean isEmpty() {
        return this.nodes.isEmpty();
    }

    public void clear() {
        this.nodes.clear();
        this.nextId = 0;
    }

    // ------------------------------------------------------------------ building

    /** Only the caster and an empty place, whose id is returned. */
    public int reset() {
        this.clear();
        return this.set(0, ROOT);
    }

    /**
     * Puts a new element in a place, or empties what comes after it when the same is there already.
     *
     * @return the place to go on from: the first new empty one, or the element itself when nothing can follow it
     */
    public int set(int id, String key) {
        FocusElementNode place = this.nodes.get(id);
        this.cullChildren(id);
        if (place == null || place.node == null || !place.node.getKey().equals(key)) {
            this.nodes.remove(id);
            FocusElementNode next = new FocusElementNode();
            next.node = (FocusNode) FocusEngine.getElement(key);
            next.id = this.nextId();
            if (place != null) {
                next.x = place.x;
                next.y = place.y;
                FocusElementNode above = this.nodes.get(place.parent);
                if (above != null) {
                    next.parent = above.id;
                    for (int i = 0; i < above.children.length; i++) {
                        if (above.children[i] == id) {
                            above.children[i] = next.id;
                        }
                    }
                }
            }
            next.target = next.node.canSupply(FocusNode.EnumSupplyType.TARGET);
            next.trajectory = next.node.canSupply(FocusNode.EnumSupplyType.TRAJECTORY);
            this.nodes.put(next.id, next);
            place = next;
        }
        if (!place.target && !place.trajectory) {
            return place.id;
        }
        place.children = place.node instanceof FocusModSplit
                ? new int[] {this.blank(place, -1), this.blank(place, 1)} : new int[] {this.blank(place, 0)};
        return place.children[0];
    }

    private int blank(FocusElementNode above, int side) {
        FocusElementNode blank = new FocusElementNode();
        blank.parent = above.id;
        blank.id = this.nextId();
        blank.x = above.x + side;
        blank.y = above.y + 1;
        this.nodes.put(blank.id, blank);
        return blank.id;
    }

    private int nextId() {
        while (this.nodes.containsKey(this.nextId)) {
            this.nextId++;
        }
        return this.nextId;
    }

    private void cullChildren(int id) {
        FocusElementNode node = this.nodes.get(id);
        if (node != null) {
            for (int child : node.children) {
                this.cullChildren(child);
                this.nodes.remove(child);
            }
            node.children = new int[0];
        }
    }

    /** The elements that may take the place: media, effects, then modifiers. */
    public List<String> parts(int id, Player player) {
        FocusElementNode place = this.nodes.get(id);
        FocusElementNode above = place == null ? null : this.nodes.get(place.parent);
        if (above == null || above.node == null) {
            return List.of();
        }
        boolean hasMedium = false;
        boolean exclusive = false;
        Set<String> excluded = new HashSet<>(Set.of(ROOT));
        for (FocusElementNode other : this.nodes.values()) {
            if (other.node instanceof FocusMedium && !(other.node instanceof FocusMediumRoot)) {
                hasMedium = true;
                exclusive |= other.node.isExclusive();
            }
            if (other.node != null && other.node.isExclusive()) {
                excluded.add(other.node.getKey());
            }
        }
        List<String> media = new ArrayList<>();
        List<String> effects = new ArrayList<>();
        List<String> modifiers = new ArrayList<>();
        for (String key : FocusEngine.getElements()) {
            if (excluded.contains(key) || !(FocusEngine.getElement(key) instanceof FocusNode node) || !fits(above.node, node) || !knows(player, node)) {
                continue;
            }
            switch (node.getType()) {
                case EFFECT -> effects.add(key);
                case MEDIUM -> {
                    if (!exclusive && !(hasMedium && node.isExclusive())) {
                        media.add(key);
                    }
                }
                case MOD -> modifiers.add(key);
                default -> {}
            }
        }
        List<String> parts = new ArrayList<>();
        for (List<String> kind : List.of(media, effects, modifiers)) {
            Collections.sort(kind);
            parts.addAll(kind);
        }
        return parts;
    }

    private static boolean fits(FocusNode above, FocusNode node) {
        if (node.mustBeSupplied() != null) {
            for (FocusNode.EnumSupplyType type : node.mustBeSupplied()) {
                if (above.canSupply(type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean knows(Player player, FocusNode node) {
        return node.getResearch() == null || ThaumcraftCapabilities.knowsResearchStrict(player, node.getResearch());
    }

    // ------------------------------------------------------------------ layout

    /** Spreads the branches out, so that no two elements share a place. */
    public void layout() {
        FocusElementNode first = null;
        for (FocusElementNode node : this.nodes.values()) {
            if (node.node instanceof FocusModSplit && (first == null || node.y < first.y)) {
                first = node;
            }
        }
        if (first != null) {
            int width = this.spread(first, 0);
            this.move(first, width / 2);
        }
        for (FocusElementNode node : this.nodes.values()) {
            if (node.node instanceof FocusModSplit) {
                FocusElementNode above = this.nodes.get(node.parent);
                if (above != null && above.node != null && !(above.node instanceof FocusModSplit)) {
                    node.x = above.x;
                } else {
                    int sum = 0;
                    for (int child : node.children) {
                        sum += this.nodes.get(child).x;
                    }
                    node.x = sum / node.children.length;
                }
            }
        }
    }

    /** From the left: what is below a split is on both its sides, everything else is under what it follows. */
    private int spread(FocusElementNode node, int left) {
        if (node.children.length > 0) {
            left = this.spread(this.nodes.get(node.children[0]), left);
        }
        if (node.children.length == 1) {
            node.x = this.nodes.get(node.children[0]).x;
            return left;
        }
        node.x = left++;
        return node.children.length > 1 ? this.spread(this.nodes.get(node.children[1]), left) : left;
    }

    private void move(FocusElementNode node, int amount) {
        for (int child : node.children) {
            this.move(this.nodes.get(child), amount);
        }
        node.x -= amount;
    }

    // ------------------------------------------------------------------ making the focus

    /** Counts what the elements take, and how much more the repeated ones do. */
    public Cost cost() {
        int complexity = 0;
        AspectList crystals = new AspectList();
        boolean unfinished = false;
        Map<String, Integer> count = new HashMap<>();
        for (FocusElementNode node : this.nodes.values()) {
            if (node.node == null) {
                unfinished = true;
                continue;
            }
            node.complexityMultiplier = 0.5F * (count.merge(node.node.getKey(), 1, Integer::sum) + 1);
            complexity = (int) (complexity + node.node.getComplexity() * node.complexityMultiplier);
            if (node.node.getAspect() != null) {
                crystals.add(node.node.getAspect(), 1);
            }
        }
        return new Cost(complexity, crystals, unfinished);
    }

    /** Whether the player could have made this plan. 1.12 looked at the research of the elements only and took the client's word for the rest. */
    public boolean isAllowed(Player player) {
        Map<String, Integer> count = new HashMap<>();
        int media = 0;
        boolean exclusive = false;
        for (FocusElementNode place : this.nodes.values()) {
            FocusNode node = place.node;
            if (node == null || !knows(player, node)) {
                return false;
            }
            for (String key : node.getSettingList()) {
                NodeSetting setting = node.getSetting(key);
                if (setting.getResearch() != null && !ThaumcraftCapabilities.knowsResearchStrict(player, setting.getResearch())
                        && setting.getValue() != ((FocusNode) FocusEngine.getElement(node.getKey())).getSettingValue(key)) {
                    return false;
                }
            }
            if (place.id == 0) {
                continue;
            }
            if (!fits(this.nodes.get(place.parent).node, node) || count.merge(node.getKey(), 1, Integer::sum) > 1 && node.isExclusive()) {
                return false;
            }
            if (node instanceof FocusMedium) {
                media++;
                exclusive |= node.isExclusive();
            }
        }
        return !this.isEmpty() && !(exclusive && media > 1);
    }

    public @Nullable FocusPackage generateFocus() {
        Cost cost = this.cost();
        if (this.isEmpty() || cost.unfinished()) {
            return null;
        }
        FocusPackage core = new FocusPackage();
        core.setComplexity(cost.complexity());
        this.traverse(core, this.nodes.get(0));
        return core;
    }

    private void traverse(FocusPackage pack, FocusElementNode node) {
        pack.addNode(node.node);
        if (node.children.length == 1) {
            this.traverse(pack, this.nodes.get(node.children[0]));
        } else if (node.node instanceof FocusModSplit split) {
            split.getSplitPackages().clear();
            for (int child : node.children) {
                FocusPackage part = new FocusPackage();
                this.traverse(part, this.nodes.get(child));
                split.getSplitPackages().add(part);
            }
        }
    }

    // ------------------------------------------------------------------ data

    public List<CompoundTag> serialize() {
        return this.nodes.values().stream().map(FocusElementNode::serialize).toList();
    }

    /** Takes over a plan, or nothing when it is no tree that starts with the caster. */
    public void deserialize(List<CompoundTag> list) {
        this.clear();
        if (list.size() > MAX_NODES) {
            return;
        }
        for (CompoundTag nbt : list) {
            FocusElementNode node = new FocusElementNode();
            node.deserialize(nbt);
            this.nodes.put(node.id, node);
        }
        FocusElementNode root = this.nodes.get(0);
        Set<Integer> seen = new HashSet<>();
        if (root == null || !(root.node instanceof FocusMediumRoot) || !this.isTree(root, seen) || seen.size() != this.nodes.size()) {
            this.clear();
        }
    }

    /** Whether all below the node know each other, have as many places after them as they should and are not in {@code seen} yet. */
    private boolean isTree(FocusElementNode node, Set<Integer> seen) {
        int places = node.node instanceof FocusModSplit ? 2 : node.node != null && node.node.willSupply() != null ? 1 : 0;
        if (!seen.add(node.id) || node.children.length != places) {
            return false;
        }
        for (int id : node.children) {
            FocusElementNode child = this.nodes.get(id);
            if (child == null || child.parent != node.id || !this.isTree(child, seen)) {
                return false;
            }
        }
        return true;
    }
}
