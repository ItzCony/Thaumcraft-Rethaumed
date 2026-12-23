package thaumcraft.common.items.casters.foci;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.casters.IFocusBlockPicker;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;
import thaumcraft.common.lib.utils.BlockUtils;

/** Port of 1.12.2 FocusEffectExchange: swaps blocks for the one that the gauntlet has picked. */
public class FocusEffectExchange extends FocusEffectBase implements IFocusBlockPicker {
    private static final int BAMF_COLOR = 8038177;

    public FocusEffectExchange() {
        super("EXCHANGE", "FOCUSEXCHANGE", Aspect.EXCHANGE);
    }

    /** The brackets of 1.12 left only the last part of it. */
    @Override
    public int getComplexity() {
        int fortune = this.getSettingValue("fortune");
        return 5 + this.getSettingValue("silk") * 4 + (fortune == 0 ? 0 : (fortune + 1) * 3);
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        if (!(target instanceof BlockHitResult hit)) {
            return false;
        }
        if (this.getPackage().getCaster() instanceof Player player) {
            ItemStack stack = player.getMainHandItem().getItem() instanceof ICaster ? player.getMainHandItem() : player.getOffhandItem();
            ItemStack picked = stack.getItem() instanceof ICaster caster ? caster.getPickedBlock(stack) : ItemStack.EMPTY;
            if (stack.getItem() instanceof ICaster && !picked.isEmpty()) {
                ServerLevel level = this.level();
                BlockPos pos = hit.getBlockPos().immutable();
                BlockState source = level.getBlockState(pos);
                boolean silk = this.getSettingValue("silk") > 0;
                int fortune = this.getSettingValue("fortune");
                ServerTasks.schedule(level, 0, () -> swap(level, pos, source, picked, player, silk, fortune,
                        0.25F + (silk ? 0.25F : 0.0F) + fortune * 0.1F));
                return true;
            }
            return stack.getItem() instanceof ICaster;
        }
        return false;
    }

    /** 1.12 ServerEvents.tickBlockSwap: the player gives a {@code target} and the aura some vis for what was there. */
    private static void swap(ServerLevel level, BlockPos pos, BlockState source, ItemStack target, Player player, boolean silk, int fortune, float visCost) {
        BlockState state = level.getBlockState(pos);
        if (state.getDestroySpeed(level, pos) < 0.0F || !BlockUtils.isUnchanged(level, pos, source) || AuraHelper.getVis(level, pos) < visCost
                || !level.mayInteract(player, pos) || target.is(state.getBlock().asItem())
                || EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, pos), Direction.UP)) {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            Optional<ItemStack> given = player.getInventory().getNonEquipmentItems().stream()
                    .filter(stack -> ItemStack.isSameItemSameComponents(stack, target)).findFirst();
            if (given.isEmpty()) {
                return;
            }
            given.get().shrink(1);
            ItemStack tool = BlockUtils.enchantedTool(level, ItemStack.EMPTY, false, silk, fortune);
            List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, tool);
            for (ItemStack drop : drops) {
                if (!player.getInventory().add(drop)) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
                }
            }
            AuraHelper.drainVis(level, pos, visCost, false);
        }
        // 1.12 dropped what is no block, but nothing else can be picked
        if (target.getItem() instanceof BlockItem item) {
            level.setBlock(pos, item.getBlock().defaultBlockState(), Block.UPDATE_ALL);
        }
        PacketDistributor.sendToPlayersNear(level, null, pos.getX(), pos.getY(), pos.getZ(), 32.0,
                new BlockBamfPayload(Vec3.atCenterOf(pos), Optional.of(BAMF_COLOR), true, false, Optional.empty()));
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {fortune(), silk()};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.ENCHANTMENT_TABLE_USE, 0.2F, 2.0F + gaussian(caster, 0.05F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = 9;
        part.redStart = 0.25F + random.nextFloat() * 0.25F;
        part.greenStart = 0.25F + random.nextFloat() * 0.25F;
        part.blueStart = 0.25F + random.nextFloat() * 0.25F;
        part.alpha = new float[] {0.0F, 0.6F, 0.6F, 0.0F};
        part.partStart = 448;
        part.partNum = 9;
        part.scale = new float[] {0.5F, 0.25F};
        part.grav = (float) (random.nextGaussian() * 0.01F);
        part.wander = new float[] {0.0025F, 0.0025F, 0.0025F};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX + random.nextGaussian() * 0.01, motionY + random.nextGaussian() * 0.01,
                motionZ + random.nextGaussian() * 0.01, part);
    }
}
