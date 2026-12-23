package thaumcraft.common.entities.construct;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.container.ContainerConstruct;
import thaumcraft.init.ModSounds;

/**
 * What the crossbow turrets and the arcane bore of 1.12.2 have in common: they hardly move, work with what is in their
 * hand, and come down again when their owner crouches.
 */
public abstract class EntityPlacedConstruct extends EntityOwnedConstruct {
    private final Supplier<? extends Item> placer;
    /** How many times less than others it moves to the side. */
    private final double weight;
    /** The ticks in which it heals a point. */
    private final int healing;

    protected EntityPlacedConstruct(EntityType<? extends EntityPlacedConstruct> type, Level level, Supplier<? extends Item> placer, double weight, int healing) {
        super(type, level);
        this.placer = placer;
        this.weight = weight;
        this.healing = healing;
    }

    /** Whether that is something for its hand. */
    public abstract boolean canHold(ItemStack stack);

    /** Where the slot of its hand is in the window. */
    public int getSlotX() {
        return 80;
    }

    /** @param rail the rail it is on, by itself or in a cart */
    protected abstract void serverTick(ServerLevel level, @Nullable BlockState rail);

    @Override
    public void tick() {
        super.tick();
        if (!this.isRemoved() && this.level() instanceof ServerLevel level) {
            this.setYRot(this.getYHeadRot());
            if (this.tickCount % this.healing == 0) {
                this.heal(1.0F);
            }
            this.serverTick(level, this.getRail());
        }
    }

    private @Nullable BlockState getRail() {
        BlockState below = this.level().getBlockState(this.blockPosition().below());
        BlockState rail = BaseRailBlock.isRail(below) ? below : this.level().getBlockState(this.blockPosition());
        return BaseRailBlock.isRail(rail) ? rail : null;
    }

    /** The block it is in, also when it stands a little lower than that. */
    protected BlockPos getPlace() {
        return BlockPos.containing(this.getX(), this.getY() + 0.5, this.getZ());
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        super.move(type, movement.multiply(1.0 / this.weight, 1.0, 1.0 / this.weight));
    }

    @Override
    public void knockback(double power, double x, double z) {
        super.knockback(power, x, z);
        Vec3 movement = this.getDeltaMovement();
        this.setDeltaMovement(movement.x, Math.min(0.1, movement.y), movement.z);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // 1.12 jolted the body, which follows the head anyway, so nobody saw it
        this.setYHeadRot(this.getYHeadRot() + (float) this.random.nextGaussian() * 45.0F);
        this.setXRot(this.getXRot() + (float) this.random.nextGaussian() * 20.0F);
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isRemoved() || !this.isOwner(player) || player.getItemInHand(hand).is(Items.NAME_TAG)) {
            return super.mobInteract(player, hand);
        }
        if (this.level() instanceof ServerLevel level) {
            if (player.isShiftKeyDown()) {
                this.playSound(ModSounds.ZAP.get(), 1.0F, 1.0F);
                this.dropHeld(level);
                this.spawnAtLocation(level, new ItemStack(this.placer.get()), 0.5F);
                this.discard();
            } else {
                player.openMenu(new SimpleMenuProvider((id, inventory, _) -> new ContainerConstruct(id, inventory, this), this.getDisplayName()),
                        buffer -> buffer.writeVarInt(this.getId()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    private void dropHeld(ServerLevel level) {
        ItemStack held = this.getMainHandItem();
        this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        this.spawnAtLocation(level, held, 0.5F);
    }

    /** All that is left in its hand. 1.12 now and then dropped it twice. */
    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        this.dropHeld(level);
    }
}
