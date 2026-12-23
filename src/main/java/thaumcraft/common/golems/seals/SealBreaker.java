package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.lib.utils.InventoryUtils.InvFilter;

/** Port of 1.12.2 SealBreaker: breaks the blocks of its area. */
public class SealBreaker extends SealFiltered implements ISealConfigArea {
    private int delay = new Random().nextInt(42);
    /** From the id of the task to its block. */
    private final Map<Integer, BlockPos> cache = new HashMap<>();

    public SealBreaker() {
        this(new SealToggle(true, "pmeta", "golem.prop.meta"));
    }

    protected SealBreaker(SealToggle... props) {
        super(props);
    }

    @Override
    public String getKey() {
        return "thaumcraft:breaker";
    }

    protected boolean isSilky() {
        return false;
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay % 100 == 0) {
            this.cache.keySet().removeIf(id -> TaskHandler.getTask(level, id) == null);
        }
        this.delay++;
        BlockPos pos = GolemHelper.getPosInArea(seal, this.delay);
        if (!this.cache.containsValue(pos) && this.isValidBlock(level, pos)) {
            Task task = new Task(seal.getSealPos(), pos);
            task.setPriority(seal.getPriority());
            task.setData((int) (level.getBlockState(pos).getDestroySpeed(level, pos) * 10.0F));
            TaskHandler.addTask(level, task);
            this.cache.put(task.getId(), pos);
        }
    }

    private boolean isValidBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        ItemStack block = new ItemStack(state.getBlock());
        InvFilter filter = new InvFilter(!this.props[0].value, true, false, false);
        for (ItemStack entry : this.getInv()) {
            // sic: a whitelist wants the block to be all of its entries at once
            if (!entry.isEmpty() && InventoryUtils.areItemStacksEqual(block, entry, filter) == this.isBlacklist()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        BlockPos pos = task.getPos();
        if (this.cache.containsKey(task.getId()) && this.isValidBlock(level, pos)) {
            BlockState state = level.getBlockState(pos);
            int golemId = golem.getGolemEntity().getId();
            golem.swingArm();
            int blow = this.isSilky() ? 7 : 21;
            if (task.getData() > blow) {
                float hardness = state.getDestroySpeed(level, pos) * 10.0F;
                task.setLifespan((short) Math.max(task.getLifespan(), 10));
                task.setData(task.getData() - blow);
                SoundType sound = state.getSoundType(level, pos, golem.getGolemEntity());
                level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, (sound.getVolume() + 0.7F) / 8.0F, sound.getPitch() * 0.5F);
                level.destroyBlockProgress(golemId, pos, (int) (9.0F * (1.0F - task.getData() / hardness)));
                return false;
            }
            level.destroyBlockProgress(golemId, pos, 10);
            BlockUtils.harvestBlock(GolemInteractionHelper.fakePlayer(level, golem), pos, true, this.isSilky(), 0, true);
            if (state.getBlock() instanceof LiquidBlock) {
                level.removeBlock(pos, false); // a player leaves liquids where they are nowadays
            }
            golem.addRankXp(1);
            this.cache.remove(task.getId());
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (this.cache.containsKey(task.getId()) && this.isValidBlock(golem.getGolemWorld(), task.getPos())) {
            return true;
        }
        task.setSuspended(true);
        return false;
    }

    @Override
    public void onTaskSuspension(ServerLevel level, Task task) {
        this.cache.remove(task.getId());
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.BREAKER);
    }
}
