package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.devices.BlockLevitator;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileLevitator: pushes everything in a column away from its face, as long as nothing solid is in the way. */
public class TileLevitator extends TileThaumcraft {
    private static final int[] RANGES = {4, 8, 16, 32};
    private static final double MAX_SPEED = 0.35F;

    private int range = 1;
    /** How far the way is known to be free; one block is looked at every tick. */
    private int rangeActual;
    private int counter;
    /** In 1/1200 of a vis. */
    private int vis;

    public TileLevitator(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LEVITATOR.get(), pos, state);
    }

    /** Runs on both sides, players move on their own client. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileLevitator tile) {
        Direction facing = state.getValue(BlockLevitator.FACING);
        tile.look(level, pos, facing);
        if (!level.isClientSide() && tile.vis < 10) {
            int before = tile.vis;
            tile.vis = (int) (tile.vis + AuraHelper.drainVis(level, pos, 1.0F, false) * 1200.0F);
            if (tile.vis != before) {
                tile.sync();
            }
        }
        if (tile.rangeActual > 0 && tile.vis > 0 && state.getValue(BlockLevitator.ENABLED)) {
            tile.push(level, pos, facing);
        }
    }

    private void look(Level level, BlockPos pos, Direction facing) {
        if (this.rangeActual > RANGES[this.range]) {
            this.rangeActual = 0;
        }
        int distance = 1 + this.counter % RANGES[this.range];
        if (level.getBlockState(pos.relative(facing, distance)).isSolidRender()) {
            this.rangeActual = Math.min(this.rangeActual, distance);
            this.counter = -1;
        } else {
            this.rangeActual = Math.max(this.rangeActual, distance);
        }
        this.counter++;
    }

    private void push(Level level, BlockPos pos, Direction facing) {
        boolean lifted = false;
        for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(pos).expandTowards(facing.getUnitVec3().scale(this.rangeActual)))) {
            if (!(entity instanceof ItemEntity || entity.isPushable() || entity instanceof Horse)) {
                continue;
            }
            lifted = true;
            if (level.isClientSide()) {
                this.drawFXAt(entity, level.getRandom());
                this.drawFX(facing, 0.6F, level.getRandom());
            }
            entity.setDeltaMovement(moved(entity, facing));
            entity.resetFallDistance();
            this.vis -= this.getCost();
            if (this.vis <= 0) {
                break;
            }
        }
        if (level.isClientSide()) {
            this.drawFX(facing, 0.1F, level.getRandom());
        } else if (lifted && this.counter % 20 == 0) {
            this.setChanged();
        }
    }

    private static Vec3 moved(Entity entity, Direction facing) {
        Vec3 way = entity.getDeltaMovement();
        if (entity.isShiftKeyDown() && facing == Direction.UP) { // sinks slowly
            return way.y < 0.0 ? way.multiply(1.0, 0.9F, 1.0) : way;
        }
        way = way.add(facing.getUnitVec3().scale(0.1F));
        if (facing.getAxis() != Direction.Axis.Y && !entity.onGround()) {
            way = new Vec3(way.x, (way.y < 0.0 ? way.y * 0.9F : way.y) + 0.08F, way.z);
        }
        return new Vec3(Mth.clamp(way.x, -MAX_SPEED, MAX_SPEED), Mth.clamp(way.y, -MAX_SPEED, MAX_SPEED), Mth.clamp(way.z, -MAX_SPEED, MAX_SPEED));
    }

    private void drawFX(Direction facing, float chance, RandomSource random) {
        if (random.nextFloat() < chance) {
            FXDispatcher.INSTANCE.drawLevitatorParticles(this.worldPosition.getX() + 0.25F + random.nextFloat() * 0.5F,
                    this.worldPosition.getY() + 0.25F + random.nextFloat() * 0.5F, this.worldPosition.getZ() + 0.25F + random.nextFloat() * 0.5F,
                    facing.getStepX() / 50.0, facing.getStepY() / 50.0, facing.getStepZ() / 50.0);
        }
    }

    private void drawFXAt(Entity entity, RandomSource random) {
        if (random.nextFloat() < 0.1F) {
            FXDispatcher.INSTANCE.drawLevitatorParticles(entity.getX() + (random.nextFloat() - random.nextFloat()) * entity.getBbWidth(),
                    entity.getY() + random.nextFloat() * entity.getBbHeight(), entity.getZ() + (random.nextFloat() - random.nextFloat()) * entity.getBbWidth(),
                    (random.nextFloat() - random.nextFloat()) * 0.01, (random.nextFloat() - random.nextFloat()) * 0.01, (random.nextFloat() - random.nextFloat()) * 0.01);
        }
    }

    /** Vis per minute and creature, or 1/1200 of it per tick. */
    public int getCost() {
        return RANGES[this.range] * 2;
    }

    public void increaseRange(Player player) {
        this.rangeActual = 0;
        if (!player.level().isClientSide()) {
            this.range = (this.range + 1) % RANGES.length;
            this.sync();
            player.sendSystemMessage(Component.translatable("tc.levitator", RANGES[this.range], this.getCost()));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putByte("range", (byte) this.range);
        output.putInt("vis", this.vis);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.range = Mth.clamp(input.getByteOr("range", (byte) 1), 0, RANGES.length - 1);
        this.vis = input.getIntOr("vis", 0);
    }
}
