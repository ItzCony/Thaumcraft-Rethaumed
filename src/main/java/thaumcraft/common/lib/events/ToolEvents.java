package thaumcraft.common.lib.events;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.entities.EntityFollowingItem;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.network.fx.ScanSourcePayload;
import thaumcraft.common.lib.network.fx.SlashPayload;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModDataMaps;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 ToolEvents: what the infusion enchantments do. The rare earth in ores is a loot modifier now, and the
 * blocks that wait for Salis Mundus are in DustTriggerMultiblock.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ToolEvents {
    /** The side of a block that a player last hit. */
    private static final Map<Player, Direction> LAST_FACE_CLICKED = new WeakHashMap<>();
    /** The blocks around the first one do not break those around them. */
    private static boolean destroying;
    /** The far end of a vein leaves no experience. */
    private static boolean burrowing;

    private static int level(ItemStack stack, EnumInfusionEnchantment enchantment) {
        return EnumInfusionEnchantment.getInfusionEnchantmentLevel(stack, enchantment);
    }

    private static boolean has(ItemStack stack, EnumInfusionEnchantment enchantment) {
        return level(stack, enchantment) > 0;
    }

    private static ItemStack held(Player player) {
        return player.getItemInHand(player.getUsedItemHand());
    }

    private static void wear(ItemStack stack, Player player) {
        if (EntityArcaneBore.isBore(player)) {
            player.takeXpDelay++; // it wears its pickaxe itself, by the number of blocks
            return;
        }
        stack.hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
    }

    private static boolean isToolEffective(ItemStack stack, BlockState state) {
        return stack.getDestroySpeed(state) > 1.0F;
    }

    @SubscribeEvent
    static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        Entity target = event.getTarget();
        int rank = level(held(player), EnumInfusionEnchantment.ARCING);
        if (rank == 0 || !target.isAlive() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        int count = 0;
        DamageSource source = level.damageSources().playerAttack(player);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F;
        for (Entity one : level.getEntities(player, target.getBoundingBox().inflate(1.5 + rank, 1.0F + rank / 2.0F, 1.5 + rank))) {
            if (!(one instanceof Mob mob) || one == target || !one.isAlive() || EntityUtils.isFriendly(player, one)) {
                continue;
            }
            player.setLastHurtMob(one);
            if (mob.hurtServer(level, source, damage)) {
                EnchantmentHelper.doPostAttackEffectsWithItemSource(level, mob, source, null); // thorns
                float yaw = player.getYRot() * Mth.DEG_TO_RAD;
                mob.push(-Mth.sin(yaw) * 0.5F, 0.1, Mth.cos(yaw) * 0.5F);
                slash(level, target, one);
                if (++count >= rank) {
                    break;
                }
            }
        }
        if (count > 0) {
            player.playSound(ModSounds.WIND.get(), 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
            slash(level, player, target);
        }
    }

    private static void slash(ServerLevel level, Entity from, Entity to) {
        PacketDistributor.sendToPlayersNear(level, null, from.getX(), from.getY(), from.getZ(), 64.0, new SlashPayload(from.getId(), to.getId()));
    }

    /** 1.12 asked the main hand once for each hand. */
    @SubscribeEvent
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        int rank = level(stack, EnumInfusionEnchantment.SOUNDING);
        if (rank > 0) {
            stack.hurtAndBreak(5, player, event.getHand().asEquipmentSlot());
            event.getLevel().playSound(null, event.getPos(), ModSounds.WANDFAIL.get(), SoundSource.BLOCKS,
                    0.2F, 0.2F + event.getLevel().getRandom().nextFloat() * 0.2F);
            PacketDistributor.sendToPlayer(player, new ScanSourcePayload(event.getPos(), rank));
        }
    }

    @SubscribeEvent
    static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide() && event.getFace() != null) {
            LAST_FACE_CLICKED.put(event.getEntity(), event.getFace());
        }
    }

    @SubscribeEvent
    static void onBreakBlock(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = held(player);
        BlockState state = event.getState();
        if (has(stack, EnumInfusionEnchantment.BURROWING) && isToolEffective(stack, state)
                && (BlockUtils.isWoodLog(state) || BlockUtils.isOreBlock(state))) {
            event.setCanceled(true);
            event.setNotifyClient(true);
            wear(stack, player);
            burrowing = true;
            BlockUtils.breakFurthestBlock(player, event.getPos(), state);
            burrowing = false;
        }
    }

    @SubscribeEvent
    static void onBlockDrops(BlockDropsEvent event) {
        if (burrowing) {
            burrowing = false; // the blocks around it do
            event.setDroppedExperience(0);
        }
        if (!(event.getBreaker() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = held(player);
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        int refining = level(stack, EnumInfusionEnchantment.REFINING);
        if (refining > 0 && isToolEffective(stack, event.getState())) {
            refine(level, pos, event.getDrops(), (refining + 1) * 0.125F);
        }
        if (player.isShiftKeyDown()) {
            return;
        }
        if (!destroying && has(stack, EnumInfusionEnchantment.DESTRUCTIVE)) {
            destroying = true;
            try {
                destroyAround(level, pos, player, stack);
            } finally {
                destroying = false;
            }
        }
        if (has(stack, EnumInfusionEnchantment.COLLECTOR)) {
            event.getDrops().replaceAll(item -> follow(item, player));
        }
        if (has(stack, EnumInfusionEnchantment.LAMPLIGHT)) {
            // the light needs a moment to fill the gap
            ServerTasks.schedule(level, 2, () -> {
                BlockState glimmer = ModBlocks.EFFECT_GLIMMER.get().defaultBlockState();
                if (level.isEmptyBlock(pos) && level.getBlockState(pos) != glimmer && level.getMaxLocalRawBrightness(pos) < 10) {
                    level.setBlockAndUpdate(pos, glimmer);
                }
            });
        }
    }

    /** 1.12 Utils.findSpecialMiningResult: ores become native clusters. */
    private static void refine(ServerLevel level, BlockPos pos, List<ItemEntity> drops, float chance) {
        boolean refined = false;
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            ModDataMaps.MiningResult special = stack.typeHolder().getData(ModDataMaps.SPECIAL_MINING_RESULT);
            if (special != null && level.getRandom().nextFloat() <= chance * special.chance()) {
                ItemStack result = special.result().create();
                result.setCount(result.getCount() * stack.getCount());
                drop.setItem(result);
                refined = true;
            }
        }
        if (refined) {
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.2F, 0.7F + level.getRandom().nextFloat() * 0.2F);
        }
    }

    private static void destroyAround(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack stack) {
        Direction face = LAST_FACE_CLICKED.get(player);
        if (face == null) {
            face = BlockUtils.directionFromEntity(pos, player);
        }
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                BlockPos near = switch (face.getAxis()) {
                    case Y -> pos.offset(a, 0, b);
                    case Z -> pos.offset(a, b, 0);
                    case X -> pos.offset(0, b, a);
                };
                BlockState state = level.getBlockState(near);
                if (!near.equals(pos) && state.getDestroySpeed(level, near) >= 0.0F && isToolEffective(stack, state)) {
                    wear(stack, player);
                    BlockUtils.harvestBlock(player, near, false);
                }
            }
        }
    }

    private static EntityFollowingItem follow(ItemEntity item, Entity target) {
        EntityFollowingItem follower = new EntityFollowingItem(item.level(), item.getX(), item.getY(), item.getZ(), item.getItem().copy(), target, 10);
        follower.setDeltaMovement(item.getDeltaMovement());
        follower.setDefaultPickUpDelay();
        return follower;
    }

    @SubscribeEvent
    static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack stack = held(player);
        Collection<ItemEntity> drops = event.getDrops();
        int rank = level(stack, EnumInfusionEnchantment.ESSENCE);
        if (rank > 0) {
            dropEssence(event.getEntity(), rank, drops);
        }
        if (has(stack, EnumInfusionEnchantment.COLLECTOR)) {
            List<EntityFollowingItem> followers = drops.stream().map(item -> follow(item, player)).toList();
            drops.clear();
            drops.addAll(followers);
        }
    }

    private static void dropEssence(LivingEntity victim, int rank, Collection<ItemEntity> drops) {
        AspectList tags = AspectHelper.getEntityAspects(victim);
        RandomSource rand = victim.level().getRandom();
        if (tags == null || rand.nextInt(5) >= rank) {
            return;
        }
        AspectList left = tags.copy();
        for (int count = 0; count < rank && left.size() > 0; count++) {
            Aspect aspect = left.getAspects()[rand.nextInt(left.size())];
            left.remove(aspect, 1);
            drops.add(new ItemEntity(victim.level(), victim.getX(), victim.getEyeY(), victim.getZ(), ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect)));
            if (rand.nextInt(rank) == 0) {
                count += 1 + rand.nextInt(2);
            }
        }
    }

    private ToolEvents() {}
}
