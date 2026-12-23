package thaumcraft.common.entities.monster.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.common.blocks.basic.BlockBannerTC;
import thaumcraft.common.entities.monster.cult.EntityCultistPortal;
import thaumcraft.common.lib.network.fx.BlockArcPayload;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityCultistPortalGreater: puts up its banners, some loot, and then sends wave after wave and a praetor. */
public class EntityCultistPortalGreater extends EntityCultistPortal {
    private static final int BOSS_STAGE = 12;
    private final ServerBossEvent bossEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
    private int stage;

    public EntityCultistPortalGreater(EntityType<? extends EntityCultistPortalGreater> type, Level level) {
        super(type, level, 200, 8.0F, 2.0F);
        this.xpReward = 30;
        this.bossEvent.setDarkenScreen(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createPortalAttributes(500.0, 5.0);
    }

    @Override
    protected void serverTick(ServerLevel level) {
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth()); // 1.12 only did so where a portal never gets
        if (this.stagecounter > 0) {
            this.stagecounter--;
            if (this.stage == 0) {
                this.prepare(level);
            }
        } else if (level.getNearestPlayer(this, 48.0) == null) {
            this.stagecounter = 30 + this.random.nextInt(30);
        } else {
            level.broadcastEntityEvent(this, PULSE);
            int timing = this.cultistsAround() * 20;
            if (this.stage == BOSS_STAGE) {
                this.stagecounter = 50 + timing * 2 + this.random.nextInt(50);
                this.bring(level, ModEntities.CULTIST_LEADER.get().create(level, EntitySpawnReason.MOB_SUMMONED), true);
            } else {
                this.stagecounter = this.stage < 5 ? 15 + this.random.nextInt(10 - this.stage) - this.stage
                        : timing + this.random.nextInt(5 + timing / 3);
                this.bring(level, this.minion(), true);
                if (this.stage > BOSS_STAGE) {
                    this.wear(level);
                }
            }
            this.stage++;
        }
        if (this.stage < BOSS_STAGE) {
            this.heal(1.0F);
        }
    }

    private void prepare(ServerLevel level) {
        int x = (int) this.getX();
        int y = this.getBlockY();
        int z = (int) this.getZ();
        if (this.stagecounter == 160) {
            level.broadcastEntityEvent(this, PULSE);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                this.conjure(level, new BlockPos(x - side.getStepX() * 6, y, z + side.getStepZ() * 6),
                        ModBlocks.BANNER_CRIMSON_CULT.get().defaultBlockState().setValue(BlockBannerTC.FACING, switch (side) {
                            case NORTH -> 8;
                            case WEST -> 12;
                            case EAST -> 4;
                            default -> 0;
                        }));
            }
        }
        if (this.stagecounter > 20 && this.stagecounter < 150 && this.stagecounter % 13 == 0) {
            BlockPos at = new BlockPos(x + this.random.nextInt(5) - this.random.nextInt(5), y, z + this.random.nextInt(5) - this.random.nextInt(5));
            if (at.getX() != x && at.getZ() != z && level.isEmptyBlock(at)) {
                level.broadcastEntityEvent(this, PULSE);
                float rare = this.random.nextFloat();
                this.conjure(level, at, (rare < 0.05F ? ModBlocks.LOOT_CRATE_RARE : rare < 0.2F ? ModBlocks.LOOT_CRATE_UNCOMMON : ModBlocks.LOOT_CRATE_COMMON)
                        .get().defaultBlockState());
            }
        }
    }

    private void conjure(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
        PacketDistributor.sendToPlayersNear(level, null, this.getX(), this.getY(), this.getZ(), 32.0,
                new BlockArcPayload(pos, this, 0.5F + this.random.nextFloat() * 0.2F, 0.0F, 0.0F));
        this.playSound(ModSounds.WANDFAIL.get(), 1.0F, 1.0F);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        EntityUtils.dropSpecialItem(this, level, new ItemStack(ModItems.PRIMORDIAL_PEARL.get()), this.getBbHeight() / 2.0F);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("stage", this.stage);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.stage = input.getIntOr("stage", 0);
    }
}
