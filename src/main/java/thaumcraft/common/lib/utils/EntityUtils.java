package thaumcraft.common.lib.utils;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.OwnableEntity;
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
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.items.IGoggles;
import thaumcraft.common.entities.EntitySpecialItem;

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
}
