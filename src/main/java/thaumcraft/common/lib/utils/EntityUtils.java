package thaumcraft.common.lib.utils;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.items.IGoggles;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.entities.ai.combat.EntityCritterAIAttackMelee;
import thaumcraft.common.entities.monster.boss.EntityThaumcraftBoss;
import thaumcraft.common.entities.monster.mods.ChampionModifier;
import thaumcraft.init.ModAttachments;

/** Port of the parts of 1.12.2 EntityUtils that have no home of their own. */
public final class EntityUtils {
    /** Goggles work worn, as a bauble too, and in the main hand. */
    public static boolean hasGoggles(@Nullable Player player) {
        if (player != null) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                ItemStack stack = player.getItemBySlot(slot);
                if (slot != EquipmentSlot.OFFHAND && stack.getItem() instanceof IGoggles goggles && goggles.showIngamePopups(stack, player)) {
                    return true;
                }
            }
            for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
                if (stack.getItem() instanceof IGoggles goggles && goggles.showIngamePopups(stack, player)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Who not to hurt: oneself, passengers, allies, pets, and players where they may not fight. */
    public static boolean isFriendly(Entity source, Entity target) {
        return source == target || source.hasIndirectPassenger(target) || source.isAlliedTo(target)
                || target instanceof OwnableEntity pet && pet.getOwner() == source
                || target instanceof Player && target.level() instanceof ServerLevel level && !level.isPvpAllowed();
    }

    /**
     * The first entity on the way that nothing solid hides.
     *
     * @param minRange how near an entity does not count
     * @param all      also those that cannot be hit
     */
    public static @Nullable EntityHitResult getPointedEntityRay(Level level, @Nullable Entity ignored, Vec3 from, Vec3 direction,
            double minRange, double range, float padding, boolean all) {
        Vec3 way = direction.scale(range);
        AABB start = ignored != null ? ignored.getBoundingBox() : new AABB(from, from).inflate(0.5);
        EntityHitResult pointed = null;
        double nearest = Double.MAX_VALUE;
        for (Entity entity : level.getEntities(ignored, start.expandTowards(way).inflate(padding))) {
            if (from.distanceTo(entity.position()) < minRange || !entity.isPickable() && !all || !clear(level, from, entity.getEyePosition())) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(Math.max(0.8F, entity.getPickRadius()));
            boolean inside = box.contains(from);
            Optional<Vec3> hit = box.clip(from, from.add(way));
            double distance = inside ? 0.0 : hit.map(from::distanceTo).orElse(Double.MAX_VALUE);
            if (distance < nearest) {
                pointed = new EntityHitResult(entity, hit.orElse(from));
                nearest = distance;
            }
        }
        return pointed;
    }

    private static boolean clear(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
                .getType() == HitResult.Type.MISS;
    }

    /** Whether nothing solid is between the middles of the two. */
    public static boolean canEntityBeSeen(Entity looking, Entity target) {
        return clear(looking.level(), looking.position().add(0.0, looking.getBbHeight() / 2.0F, 0.0),
                target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0));
    }

    /** @param fov of the cone in front of the eyes, in radians */
    public static boolean isVisibleTo(float fov, Entity looking, Entity target, float range) {
        Vec3 way = new Vec3(target.getX(), target.getY() + target.getBbHeight() / 2.0F, target.getZ()).subtract(looking.getEyePosition());
        double along = way.dot(looking.getLookAngle());
        return along / way.length() > Math.cos(fov / 2.0F) && along < range;
    }

    private EntityUtils() {}

    /** 1.12 entityDropSpecialItem: it hangs in the air where it was dropped. */
    public static void dropSpecialItem(Entity from, ServerLevel level, ItemStack stack, float height) {
        EntitySpecialItem item = new EntitySpecialItem(level, from.getX(), from.getY() + height, from.getZ(), stack);
        item.setDefaultPickUpDelay();
        item.setDeltaMovement(0.0, 0.1, 0.0);
        if (from.captureDrops() != null) {
            from.captureDrops().add(item);
        } else {
            level.addFreshEntity(item);
        }
    }

    // ------------------------------------------------------------------------------------------------ champions

    /** @param persist whether it stays in the world for good */
    public static void makeChampion(Monster mob, boolean persist) {
        if (ChampionModifier.number(mob) != ChampionModifier.UNDECIDED) {
            return;
        }
        ChampionModifier[] all = ChampionModifier.values();
        ChampionModifier modifier = mob instanceof Creeper ? ChampionModifier.BOLD : all[mob.getRandom().nextInt(all.length)];
        makeChampion(mob, modifier);
        if (persist) {
            mob.setPersistenceRequired();
        }
    }

    public static void makeChampion(Monster mob, ChampionModifier modifier) {
        mob.setData(ModAttachments.CHAMPION, modifier.ordinal());
        if (mob instanceof EntityThaumcraftBoss boss) {
            boss.setCustomName(boss.getChampionName(modifier.getName()));
        } else {
            modify(mob, Attributes.MAX_HEALTH, "champion_health", 100.0, AttributeModifier.Operation.ADD_VALUE);
            modify(mob, Attributes.ATTACK_DAMAGE, "champion_damage", 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            mob.heal(25.0F);
            mob.setCustomName(Component.empty().append(modifier.getName()).append(" ").append(mob.getName()));
        }
        switch (modifier) {
            case BOLD -> modify(mob, Attributes.MOVEMENT_SPEED, "bold", 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            case MIGHTY -> modify(mob, Attributes.ATTACK_DAMAGE, "mighty", 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            case WARDED -> {
                int ward = ChampionModifier.ward(mob);
                modify(mob, Attributes.MAX_ABSORPTION, "warded", ward, AttributeModifier.Operation.ADD_VALUE);
                mob.setAbsorptionAmount(mob.getAbsorptionAmount() + ward);
            }
            default -> {}
        }
    }

    /** What flux taint makes of a creature instead of killing it. */
    public static void makeTainted(PathfinderMob mob) {
        if (ChampionModifier.of(mob) != null) {
            return;
        }
        mob.setData(ModAttachments.CHAMPION, ChampionModifier.TAINTED.ordinal());
        if (mob instanceof EntityThaumcraftBoss boss) {
            boss.setCustomName(boss.getChampionName(ChampionModifier.TAINTED.getName()));
        } else {
            modify(mob, Attributes.MAX_HEALTH, "tainted_health", 25.0, AttributeModifier.Operation.ADD_VALUE);
            modify(mob, Attributes.ATTACK_DAMAGE, "tainted_damage", 0.5, AttributeModifier.Operation.ADD_VALUE);
            mob.heal(25.0F);
        }
        resetAI(mob);
    }

    /**
     * 1.12 ChampionModTainted.resetAI: a tainted animal goes after the players.
     * shortcut: axolotls and frogs ask only their brain for a target, so they stay harmless; give them one there if that matters.
     */
    public static void resetAI(PathfinderMob mob) {
        if (mob instanceof Monster) {
            return;
        }
        GoalSelector goals = mob.goalSelector;
        // one by one: this also stops them, or they would hold on to the legs for ever
        List.copyOf(goals.getAvailableGoals()).forEach(goal -> goals.removeGoal(goal.getGoal()));
        List.copyOf(mob.targetSelector.getAvailableGoals()).forEach(goal -> mob.targetSelector.removeGoal(goal.getGoal()));
        mob.getBrain().removeAllBehaviors(); // villagers and others think with it now
        goals.addGoal(0, new FloatGoal(mob));
        goals.addGoal(2, new EntityCritterAIAttackMelee(mob, 1.2, false));
        goals.addGoal(5, new MoveTowardsRestrictionGoal(mob, 1.0));
        if (GoalUtils.hasGroundPathNavigation(mob)) {
            goals.addGoal(6, new MoveThroughVillageGoal(mob, 1.0, false, 4, () -> false));
        }
        goals.addGoal(7, new RandomStrollGoal(mob, 1.0));
        goals.addGoal(8, new LookAtPlayerGoal(mob, Player.class, 8.0F));
        goals.addGoal(8, new RandomLookAroundGoal(mob));
        mob.targetSelector.addGoal(1, new HurtByTargetGoal(mob).setAlertOthers(ZombifiedPiglin.class));
        mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, true));
    }

    private static void modify(LivingEntity mob, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, name), amount, operation));
        }
    }
}
