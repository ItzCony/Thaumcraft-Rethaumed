package thaumcraft.api.research;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.lib.research.ResearchManager;

/** Port of 1.12.2 ScanningManager. */
public final class ScanningManager {
    private static final int MAX_SLOTS = 100;
    private static final List<IScanThing> THINGS = new ArrayList<>();

    public static void addScannableThing(IScanThing thing) {
        THINGS.add(thing);
    }

    /** Scans an Entity, an ItemStack, a BlockPos (with the inventory in it) or null, and tells the player the outcome. */
    public static void scanTheThing(ServerPlayer player, @Nullable Object object) {
        boolean found = false;
        boolean silent = false;
        for (IScanThing thing : THINGS) {
            for (String key : thing.getResearchKeys(player, object)) {
                if (key.isEmpty() || ResearchManager.progressResearch(player, key)) {
                    found = true;
                    silent |= key.isEmpty();
                    thing.onSuccess(player, object);
                }
            }
        }
        if (!silent) {
            player.sendOverlayMessage(found
                    ? Component.literal("\u00a7a\u00a7o").append(Component.translatable("tc.knownobject"))
                    : Component.literal("\u00a75\u00a7o").append(Component.translatable("tc.unknownobject")));
        }
        if (object instanceof BlockPos pos) {
            ResourceHandler<ItemResource> items = player.level().getCapability(Capabilities.Item.BLOCK, pos, null);
            if (items == null) {
                return;
            }
            int scanned = 0;
            for (int slot = 0; slot < items.size(); slot++) {
                if (items.getResource(slot).isEmpty()) {
                    continue;
                }
                if (scanned++ >= MAX_SLOTS) {
                    player.sendOverlayMessage(Component.literal("\u00a75\u00a7o").append(Component.translatable("tc.invtoolarge")));
                    break;
                }
                scanTheThing(player, items.getResource(slot).toStack(items.getAmountAsInt(slot)));
            }
        }
    }

    public static boolean isThingStillScannable(Player player, @Nullable Object object) {
        for (IScanThing thing : THINGS) {
            for (String key : thing.getResearchKeys(player, object)) {
                if (!ThaumcraftCapabilities.knowsResearchStrict(player, key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The item form of a scanned thing; empty when there is none. */
    public static ItemStack getItemFromParms(Player player, @Nullable Object obj) {
        if (obj instanceof ItemStack stack) {
            return stack;
        }
        if (obj instanceof ItemEntity item) {
            return item.getItem();
        }
        if (obj instanceof BlockPos pos) {
            BlockState state = player.level().getBlockState(pos);
            ItemStack stack = state.getCloneItemStack(player.level(), pos, false);
            if (stack.isEmpty() && state.getFluidState().is(Fluids.WATER)) {
                return new ItemStack(Items.WATER_BUCKET);
            }
            return stack.isEmpty() && state.getFluidState().is(Fluids.LAVA) ? new ItemStack(Items.LAVA_BUCKET) : stack;
        }
        return ItemStack.EMPTY;
    }

    private ScanningManager() {}
}
