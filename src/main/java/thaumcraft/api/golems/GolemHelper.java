package thaumcraft.api.golems;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.golems.seals.SealHandler;

/** Port of 1.12.2 GolemHelper. Seals are registered with {@link SealHandler#registerSeal}. */
public final class GolemHelper {
    private static final int LIST_LIMIT = 1000;
    /** Only touched on the server thread. */
    private static final Map<Level, List<ProvisionRequest>> PROVISION_REQUESTS = new WeakHashMap<>();

    public static @Nullable ISealEntity getSealEntity(Level level, @Nullable SealPos pos) {
        return SealHandler.getSealEntity(level, pos);
    }

    public static List<ProvisionRequest> getProvisionRequests(ServerLevel level) {
        return PROVISION_REQUESTS.computeIfAbsent(level, k -> new ArrayList<>());
    }

    /** Has something brought to a seal: the golem that takes it only has to hold it. */
    public static void requestProvisioning(ServerLevel level, ISealEntity seal, ItemStack stack, boolean anyDamage) {
        request(level, new ProvisionRequest(seal, stack, anyDamage));
    }

    public static void requestProvisioning(ServerLevel level, BlockPos pos, Direction side, ItemStack stack, int ui) {
        ProvisionRequest request = new ProvisionRequest(pos, side, stack);
        request.setUI(ui);
        request(level, request);
    }

    public static void requestProvisioning(ServerLevel level, Entity entity, ItemStack stack, int ui) {
        ProvisionRequest request = new ProvisionRequest(entity, stack);
        request.setUI(ui);
        request(level, request);
    }

    private static void request(ServerLevel level, ProvisionRequest request) {
        List<ProvisionRequest> list = getProvisionRequests(level);
        if (!list.contains(request)) {
            list.add(request);
            if (list.size() > LIST_LIMIT) {
                list.remove(0);
            }
        }
    }

    /** Block number {@code count} of the area of the seal, starting over at its end. */
    public static BlockPos getPosInArea(ISealEntity seal, int count) {
        Direction face = seal.getSealPos().face();
        BlockPos area = seal.getArea();
        int xx = 1 + (area.getX() - 1) * (face.getStepX() == 0 ? 2 : 1);
        int yy = 1 + (area.getY() - 1) * (face.getStepY() == 0 ? 2 : 1);
        int zz = 1 + (area.getZ() - 1) * (face.getStepZ() == 0 ? 2 : 1);
        int qx = face.getStepX() != 0 ? face.getStepX() : 1;
        int qy = face.getStepY() != 0 ? face.getStepY() : 1;
        int qz = face.getStepZ() != 0 ? face.getStepZ() : 1;
        int y = qy * (count / zz / xx) % yy + face.getStepY();
        int x = qx * (count / zz) % xx + face.getStepX();
        int z = qz * count % zz + face.getStepZ();
        return seal.getSealPos().pos().offset(x - (face.getStepX() == 0 ? xx / 2 : 0), y - (face.getStepY() == 0 ? yy / 2 : 0),
                z - (face.getStepZ() == 0 ? zz / 2 : 0));
    }

    public static AABB getBoundsForArea(ISealEntity seal) {
        Direction face = seal.getSealPos().face();
        BlockPos area = seal.getArea();
        return new AABB(seal.getSealPos().pos().relative(face))
                .expandTowards((area.getX() - 1) * face.getStepX(), (area.getY() - 1) * face.getStepY(), (area.getZ() - 1) * face.getStepZ())
                .inflate(face.getStepX() == 0 ? area.getX() - 1 : 0, face.getStepY() == 0 ? area.getY() - 1 : 0,
                        face.getStepZ() == 0 ? area.getZ() - 1 : 0);
    }

    private GolemHelper() {}
}
