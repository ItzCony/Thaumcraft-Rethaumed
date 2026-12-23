package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.CropUtils;

/** Port of 1.12.2 SealHarvest: harvests what has grown in its area and plants it again. */
public class SealHarvest implements ISeal, ISealGui, ISealConfigArea, ISealConfigToggles {
    private static final class Replant {
        private final ItemStack seed;
        private final boolean farmland;
        /** Where what it grows on is. */
        private final Direction side;
        private int task;

        private Replant(ItemStack seed, boolean farmland, Direction side, int task) {
            this.seed = seed;
            this.farmland = farmland;
            this.side = side;
            this.task = task;
        }
    }

    private final SealToggle[] props = {new SealToggle(true, "prep", "golem.prop.replant"), new SealToggle(false, "ppro", "golem.prop.provision")};
    private final Map<BlockPos, Replant> replantTasks = new HashMap<>();
    private int delay = new Random().nextInt(33);
    private int count;

    @Override
    public String getKey() {
        return "thaumcraft:harvest";
    }

    @Override
    public SealToggle[] getToggles() {
        return this.props;
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay % 100 == 0) {
            AABB area = GolemHelper.getBoundsForArea(seal);
            this.replantTasks.entrySet().removeIf(entry -> {
                boolean outside = !area.contains(entry.getKey().getCenter());
                Task task = outside ? TaskHandler.getTask(level, entry.getValue().task) : null;
                if (task != null) {
                    task.setSuspended(true); // 1.12 looked it up by the wrong key
                }
                return outside;
            });
        }
        if (this.delay++ % 5 != 0) {
            return;
        }
        BlockPos pos = GolemHelper.getPosInArea(seal, this.count++);
        Replant replant = this.replantTasks.get(pos);
        if (CropUtils.isGrownCrop(level, pos)) {
            newTask(level, seal.getSealPos(), pos, seal.getPriority());
        } else if (this.props[0].value && replant != null && level.isEmptyBlock(pos) && TaskHandler.getTask(level, replant.task) == null) {
            replant.task = newTask(level, seal.getSealPos(), pos, seal.getPriority());
        }
    }

    private static int newTask(ServerLevel level, SealPos seal, BlockPos pos, byte priority) {
        Task task = new Task(seal, pos);
        task.setPriority(priority);
        TaskHandler.addTask(level, task);
        return task.getId();
    }

    private @Nullable Replant getReplant(Task task) {
        Replant replant = this.replantTasks.get(task.getPos());
        return replant != null && replant.task == task.getId() ? replant : null;
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        BlockPos pos = task.getPos();
        Replant replant = this.getReplant(task);
        if (CropUtils.isGrownCrop(level, pos)) {
            this.harvest(level, golem, task);
        } else if (replant != null && level.isEmptyBlock(pos) && golem.isCarrying(replant.seed)) {
            replant(level, golem, pos, replant);
        }
        task.setSuspended(true);
        return true;
    }

    private void harvest(ServerLevel level, IGolemAPI golem, Task task) {
        BlockPos pos = task.getPos();
        BlockState crop = level.getBlockState(pos);
        // some only want to be clicked
        GolemInteractionHelper.golemClick(level, golem, pos, task.getSealPos().face(), ItemStack.EMPTY, false, true);
        if (!CropUtils.isGrownCrop(level, pos)) {
            return;
        }
        BlockUtils.harvestBlock(GolemInteractionHelper.fakePlayer(level, golem), pos, true, false, 0, true);
        golem.addRankXp(1);
        golem.swingArm();
        ItemStack seed = CropUtils.getSeed(crop.getBlock());
        if (this.props[0].value && !seed.isEmpty() && crop.canSurvive(level, pos)) {
            boolean farmland = level.getBlockState(pos.below()).getBlock() instanceof FarmlandBlock;
            // 1.12 had seeds for cocoa, but took it for a block that faces any direction and never planted it
            Direction side = crop.getBlock() instanceof CocoaBlock ? crop.getValue(CocoaBlock.FACING) : Direction.DOWN;
            this.replantTasks.put(pos, new Replant(seed, farmland, side, newTask(level, task.getSealPos(), pos, task.getPriority())));
        }
    }

    private static void replant(ServerLevel level, IGolemAPI golem, BlockPos pos, Replant replant) {
        ServerPlayer player = GolemInteractionHelper.fakePlayer(level, golem);
        BlockHitResult hit = new BlockHitResult(pos.getCenter().relative(replant.side, 0.5), replant.side.getOpposite(), pos.relative(replant.side), false);
        if (replant.farmland && level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
            ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
            hoe.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, hoe, hit));
        }
        ItemStack seed = replant.seed.copy();
        if (seed.copy().useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, seed.copy(), hit)).consumesAction()) {
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
            golem.dropItem(seed);
            golem.addRankXp(1);
            golem.swingArm();
        }
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        Replant replant = this.getReplant(task);
        if (replant == null || golem.isCarrying(replant.seed)) {
            return true;
        }
        ISealEntity seal = GolemHelper.getSealEntity(golem.getGolemWorld(), task.getSealPos());
        if (this.props[1].value && seal != null && golem.getGolemWorld() instanceof ServerLevel level) {
            GolemHelper.requestProvisioning(level, seal, replant.seed, false);
        }
        return false;
    }

    @Override
    public void readCustomNBT(ValueInput input) {
        this.replantTasks.clear();
        for (ValueInput child : input.childrenListOrEmpty("replant")) {
            child.read("pos", BlockPos.CODEC).ifPresent(pos -> this.replantTasks.put(pos,
                    new Replant(child.read("seed", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY), child.getBooleanOr("farmland", false),
                            child.read("side", Direction.CODEC).orElse(Direction.DOWN), 0)));
        }
    }

    @Override
    public void writeCustomNBT(ValueOutput output) {
        if (this.props[0].value) {
            ValueOutput.ValueOutputList list = output.childrenList("replant");
            this.replantTasks.forEach((pos, replant) -> {
                ValueOutput child = list.addChild();
                child.store("pos", BlockPos.CODEC, pos);
                child.store("seed", ItemStack.OPTIONAL_CODEC, replant.seed);
                child.putBoolean("farmland", replant.farmland);
                child.store("side", Direction.CODEC, replant.side);
            });
        }
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.DEFT, EnumGolemTrait.SMART);
    }
}
