package thaumcraft.common.entities.construct;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.blocks.misc.BlockArcaneRail;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.network.fx.BoreDigPayload;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 EntityArcaneBore: digs a round tunnel with the pickaxe in its hand as long as there is redstone below it,
 * and puts what it finds in a container next to it or throws it out behind.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class EntityArcaneBore extends EntityPlacedConstruct {
    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(EntityArcaneBore.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(EntityArcaneBore.class, EntityDataSerializers.BOOLEAN);
    private static final GameProfile PROFILE = UUIDUtil.createOfflineProfile("FakeThaumcraftBore");
    private static final byte DIGGING = 16;
    private static final byte SEARCHING = 17;
    /** The vis for each block. In 1.12 a mistake kept it from being taken. */
    private static final float DIG_COST = 0.25F;
    private static final float MAX_CHARGE = 10.0F;
    /** The pickaxe wears once in so many blocks. */
    private static final int BLOCKS_PER_WEAR = 50;

    /** What the blocks that it is just breaking drop. */
    private static final List<ItemStack> MINED = new ArrayList<>();

    /** Whether it has found something to dig; the client hears of it. */
    private boolean digging;
    private @Nullable BlockPos digTarget;
    /** Where it looks into the rock; goes round in a spiral. */
    private @Nullable BlockPos digStart;
    private int spiral;
    private float currentRadius;
    private int digDelay;
    private int blocksDug;
    private int nextRumble;
    private float charge;

    public EntityArcaneBore(EntityType<? extends EntityArcaneBore> type, Level level) {
        super(type, level, ModItems.TURRET_BORE, 5.0, 50);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FACING, Direction.DOWN);
        entityData.define(ACTIVE, false);
    }

    public Direction getFacing() {
        return this.entityData.get(FACING);
    }

    public void setFacing(Direction facing) {
        this.entityData.set(FACING, facing);
    }

    public boolean isActive() {
        return this.entityData.get(ACTIVE);
    }

    /** Client: whether it has rock in front of it, and what it needs to dig. */
    public boolean isDigging() {
        return this.digging && this.isActive() && this.hasTool();
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case DIGGING -> this.digging = true;
            case SEARCHING -> this.digging = false;
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ the pickaxe

    @Override
    public boolean canHold(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES);
    }

    /** 1.12 validInventory: a pickaxe that is not about to break. */
    public boolean hasTool() {
        return this.canHold(this.getMainHandItem()) && !isWornOut(this.getMainHandItem());
    }

    public static boolean isWornOut(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() + 1 >= stack.getMaxDamage();
    }

    private int infusion(EnumInfusionEnchantment enchantment) {
        return EnumInfusionEnchantment.getInfusionEnchantmentLevel(this.getMainHandItem(), enchantment);
    }

    private int enchantment(ResourceKey<Enchantment> enchantment) {
        return this.getMainHandItem().getEnchantmentLevel(this.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment));
    }

    public int getDigRadius() {
        int radius = 0;
        if (this.canHold(this.getMainHandItem())) {
            Enchantable enchantable = this.getMainHandItem().get(DataComponents.ENCHANTABLE);
            radius = (enchantable == null ? 0 : enchantable.value() / 3) + this.infusion(EnumInfusionEnchantment.DESTRUCTIVE) * 2;
        }
        return Math.max(2, radius);
    }

    public int getDigDepth() {
        return this.getDigRadius() * 8 + this.infusion(EnumInfusionEnchantment.BURROWING) * 16;
    }

    public int getFortune() {
        return this.hasTool() ? Math.max(this.enchantment(Enchantments.FORTUNE), this.infusion(EnumInfusionEnchantment.SOUNDING)) : 0;
    }

    public int getDigSpeed(BlockState state) {
        return this.hasTool() ? (int) (this.getMainHandItem().getDestroySpeed(state) / 2.0F) + this.enchantment(Enchantments.EFFICIENCY) : 0;
    }

    public int getRefining() {
        return this.infusion(EnumInfusionEnchantment.REFINING);
    }

    public boolean hasSilkTouch() {
        return this.enchantment(Enchantments.SILK_TOUCH) > 0;
    }

    // ------------------------------------------------------------------ work

    @Override
    protected void serverTick(ServerLevel level, @Nullable BlockState rail) {
        if (this.tickCount % 10 == 0 && this.charge < MAX_CHARGE) {
            this.charge += AuraHelper.drainVis(level, this.getPlace(), MAX_CHARGE, false);
        }
        if (rail == null) {
            if (!this.isPassenger()) {
                this.entityData.set(ACTIVE, level.hasNeighborSignal(this.blockPosition().below()));
            }
        } else if (rail.is(ModBlocks.ACTIVATOR_RAIL)) {
            this.entityData.set(ACTIVE, !rail.getValue(BlockArcaneRail.POWERED));
        }
        Vec3 facing = this.getFacing().getUnitVec3();
        if (!this.isActive()) {
            this.digTarget = null;
            this.getLookControl().setLookAt(this.getX() + facing.x, this.getY(), this.getZ() + facing.z, 10.0F, 33.0F);
            return;
        }
        if (!this.hasTool()) {
            this.digTarget = null;
            return;
        }
        if (this.digTarget != null && this.charge >= DIG_COST) {
            this.getLookControl().setLookAt(this.digTarget.getX() + 0.5, this.digTarget.getY(), this.digTarget.getZ() + 0.5, 10.0F, 90.0F);
            if (this.digDelay-- <= 0 && this.dig(level, this.digTarget)) {
                this.charge -= DIG_COST;
                if (this.nextRumble <= this.tickCount) {
                    this.nextRumble = this.tickCount + 24 + this.random.nextInt(3);
                    this.playSound(ModSounds.RUMBLE.get(), 0.25F, 0.9F + this.random.nextFloat() * 0.2F);
                }
            }
        }
        if (this.digTarget == null) {
            this.findNextBlockToDig(level);
            if (this.digTarget != null) {
                level.broadcastEntityEvent(this, DIGGING);
                this.digging = true;
                PacketDistributor.sendToPlayersNear(level, null, this.digTarget.getX(), this.digTarget.getY(), this.digTarget.getZ(), 32.0,
                        new BoreDigPayload(this.digTarget, this.getId(), this.digDelay));
                return;
            }
            if (this.digging) {
                level.broadcastEntityEvent(this, SEARCHING);
                this.digging = false;
            }
            Vec3 ahead = this.getEyePosition().add(facing.scale(2.0));
            this.getLookControl().setLookAt(ahead.x, ahead.y, ahead.z, 10.0F, 33.0F);
        }
    }

    public static boolean isBore(Player player) {
        return player.getGameProfile().equals(PROFILE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onBlockDrops(BlockDropsEvent event) {
        if (event.getBreaker() instanceof Player player && isBore(player)) {
            event.getDrops().forEach(drop -> MINED.add(drop.getItem()));
            event.getDrops().clear();
        }
    }

    /** @return whether it broke something, there or further along the vein */
    private boolean dig(ServerLevel level, BlockPos pos) {
        this.digTarget = null;
        if (level.isEmptyBlock(pos)) {
            return false;
        }
        FakePlayer player = FakePlayerFactory.get(level, PROFILE);
        player.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, this.getMainHandItem());
        player.takeXpDelay = 0; // ToolEvents counts the blocks around in it, as in 1.12
        MINED.clear();
        if (BlockUtils.harvestBlock(player, pos, false, false, this.getFortune(), false)) {
            player.takeXpDelay++;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (player.takeXpDelay == 0) {
            this.goOn(this.getDigRadius()); // it may not; 1.12 removed the block all the same
            return false;
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            MINED.add(item.getItem());
            item.discard();
        }
        List<ItemStack> mined = List.copyOf(MINED);
        MINED.clear();
        mined.forEach(stack -> this.eject(level, stack));
        this.blocksDug += player.takeXpDelay;
        if (this.blocksDug >= BLOCKS_PER_WEAR) {
            this.blocksDug -= BLOCKS_PER_WEAR;
            this.getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
        }
        return true;
    }

    private void eject(ServerLevel level, ItemStack stack) {
        BlockPos place = this.getPlace();
        for (Direction side : Direction.values()) {
            if (InventoryUtils.getItemHandlerAt(level, place.relative(side), side.getOpposite()) != null) {
                InventoryUtils.ejectStackAt(level, place, side, stack);
                return;
            }
        }
        InventoryUtils.ejectStackAt(level, place, this.getFacing().getOpposite(), stack);
    }

    private void findNextBlockToDig(ServerLevel level) {
        int radius = this.getDigRadius();
        Vec3 facing = this.getFacing().getUnitVec3();
        if (this.digStart == null || this.digStart.distToCenterSqr(this.position()) > (radius + 1) * (radius + 1)) {
            this.digStart = this.blockPosition();
        }
        Vec3 start = Vec3.atCenterOf(this.digStart);
        BlockHitResult hit = this.clip(level, start, start.add(facing.scale(this.getDigDepth())));
        if (hit.getType() != HitResult.Type.MISS) {
            hit = this.clip(level, this.getEyePosition().add(facing), Vec3.atCenterOf(hit.getBlockPos()));
        }
        if (hit.getType() != HitResult.Type.MISS) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness > -1.0F && !pos.equals(this.getPlace()) && !pos.equals(this.getPlace().below())) {
                int speed = this.getDigSpeed(state);
                this.digDelay = Math.max(1, Math.max(10 - speed, (int) (hardness * 2.0F) - speed * 2));
                this.digTarget = pos;
                return;
            }
        }
        this.goOn(radius);
    }

    private BlockHitResult clip(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    /** On to the next block of the spiral. */
    private void goOn(int radius) {
        Direction facing = this.getFacing();
        Vec3 middle = new Vec3(this.getBlockX() + 0.5, this.getEyeY(), this.getBlockZ() + 0.5).add(facing.getUnitVec3());
        BlockPos next = this.digStart;
        while (next == null || next.equals(this.digStart)) {
            this.currentRadius = Math.min(this.currentRadius, radius);
            this.spiral += (int) (3.0F + Math.max(0.0F, (10.0F - this.currentRadius) * 2.0F));
            if (this.spiral >= 360) {
                this.spiral -= 360;
                this.currentRadius = this.currentRadius + 1.0F > radius ? 0.0F : this.currentRadius + 1.0F;
            }
            next = BlockPos.containing(middle.add(new Vec3(0.0, this.currentRadius, 0.0).zRot(this.spiral * Mth.DEG_TO_RAD)
                    .yRot(Mth.HALF_PI * facing.getStepX()).xRot(Mth.HALF_PI * facing.getStepY())));
        }
        this.digStart = next;
    }

    // ------------------------------------------------------------------ the rest

    /** Its owner turns it by hitting it. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker && this.isOwner(attacker)) {
            Direction facing = BlockUtils.directionFromEntity(this.getPlace(), attacker);
            if (facing != Direction.DOWN) {
                this.setFacing(facing);
            }
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("charge", this.charge);
        output.store("facing", Direction.CODEC, this.getFacing());
        output.putBoolean("active", this.isActive());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.charge = input.getFloatOr("charge", 0.0F);
        this.setFacing(input.read("facing", Direction.CODEC).orElse(Direction.DOWN));
        this.entityData.set(ACTIVE, input.getBooleanOr("active", false));
    }
}
