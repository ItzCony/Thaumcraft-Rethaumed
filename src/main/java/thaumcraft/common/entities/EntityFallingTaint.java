package thaumcraft.common.entities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.taint.BlockTaint;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityFallingTaint: a block of crusted taint that comes down. */
public class EntityFallingTaint extends Entity {
    private static final EntityDataAccessor<BlockState> TILE = SynchedEntityData.defineId(EntityFallingTaint.class, EntityDataSerializers.BLOCK_STATE);
    private BlockPos oldPos = BlockPos.ZERO;
    private int fallTime;

    public EntityFallingTaint(EntityType<? extends EntityFallingTaint> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public EntityFallingTaint(Level level, double x, double y, double z, BlockState tile, BlockPos oldPos) {
        this(ModEntities.FALLING_TAINT.get(), level);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.entityData.set(TILE, tile);
        this.oldPos = oldPos;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(TILE, Blocks.SAND.defaultBlockState());
    }

    public BlockState getBlockState() {
        return this.entityData.get(TILE);
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.BLOCKS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public void tick() {
        this.fallTime++;
        this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0));
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
        if (this.level().isClientSide()) {
            if (this.onGround() || this.fallTime == 1) {
                for (int i = 0; i < 10; i++) {
                    FXDispatcher.INSTANCE.taintLandFX(this);
                }
            }
            return;
        }
        Level level = this.level();
        BlockState tile = this.getBlockState();
        if (this.fallTime == 1) {
            if (level.getBlockState(this.oldPos) != tile) {
                this.discard();
                return;
            }
            level.removeBlock(this.oldPos, false);
        }
        BlockPos pos = this.blockPosition();
        if (!this.onGround()) {
            if (this.fallTime > 100 && (pos.getY() <= level.getMinY() || pos.getY() > level.getMaxY() + 1) || this.fallTime > 600) {
                this.discard();
            }
            return;
        }
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, -0.5, 0.7));
        BlockState here = level.getBlockState(pos);
        if (!here.is(Blocks.PISTON) && !here.is(Blocks.MOVING_PISTON) && !here.is(Blocks.PISTON_HEAD)) {
            this.playSound(ModSounds.GORE.get(), 0.5F, ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) * 0.8F);
            this.discard();
            if ((here.canBeReplaced() || here.is(ModBlocks.FLUX_GOO))
                    && !BlockTaint.canFallBelow(level, pos.below())) {
                level.setBlockAndUpdate(pos, tile);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("BlockState", BlockState.CODEC, this.getBlockState());
        output.putInt("Time", this.fallTime);
        output.store("Old", BlockPos.CODEC, this.oldPos);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(TILE, input.read("BlockState", BlockState.CODEC).orElse(Blocks.SAND.defaultBlockState()));
        this.fallTime = input.getIntOr("Time", 0);
        this.oldPos = input.read("Old", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }
}
