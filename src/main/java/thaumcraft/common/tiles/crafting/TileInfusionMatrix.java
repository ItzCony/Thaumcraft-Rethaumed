package thaumcraft.common.tiles.crafting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.casters.IInteractWithCaster;
import thaumcraft.api.crafting.IInfusionStabiliser;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.blocks.basic.BlockPillar;
import thaumcraft.common.blocks.devices.BlockPedestal;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModParticles;
import thaumcraft.init.ModRecipes;
import thaumcraft.init.ModSounds;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.lib.research.ResearchManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.SimpleContainer;
import net.neoforged.neoforge.event.EventHooks;
import java.util.UUID;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.common.lib.events.WarpEvents;

/**
 * Port of 1.12.2 TileInfusionMatrix. A caster wakes the altar up and a second click starts a recipe: every cycle takes one
 * point of essentia from a jar nearby, then the items on the pedestals go one by one. Stability changes every cycle by what
 * stands around the altar and by the instability of the recipe; below zero things start to go wrong.
 */
public class TileInfusionMatrix extends TileThaumcraft implements IInteractWithCaster {
    public static final int STABILITY_CAP = 25;
    private static final int ESSENTIA_RANGE = 12;

    // ---- saved and sent to the clients
    public boolean active;
    public boolean crafting;
    public float stability;
    private AspectList recipeEssentia = new AspectList();
    /** Items still to be taken from the pedestals. */
    private List<ItemStack> recipeIngredients = new ArrayList<>();
    private ItemStack recipeInput = ItemStack.EMPTY;
    private ItemStack recipeOutput = ItemStack.EMPTY;
    private int recipeInstability;
    /** Who started the infusion; credited with crafting the result. */
    private @Nullable UUID recipePlayer;
    /** Pedestal whose item is being taken apart; 1.12 told the clients with PacketFXInfusionSource. */
    private @Nullable BlockPos draining;

    // ---- worked out from the surroundings
    private boolean checkSurroundings = true;
    private final List<BlockPos> pedestals = new ArrayList<>();
    private final List<BlockPos> problemBlocks = new ArrayList<>();
    /** Stability gained per cycle. */
    public float stabilityReplenish;
    /** Multiplies the essentia of the recipe. */
    public float costMult = 1.0F;
    /** Ticks per cycle; half of it while crafting. */
    public int cycleTime = 20;
    private int countDelay = 10;

    private int count;
    private int itemCount;

    // ---- client animation
    public int craftCount;
    public float startUp;

    public TileInfusionMatrix(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INFUSION_MATRIX.get(), pos, state);
    }

    public AspectList getAspects() {
        return this.recipeEssentia;
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(Level level, BlockPos pos, BlockState state, TileInfusionMatrix tile) {
        tile.count++;
        if (tile.checkSurroundings) {
            tile.checkSurroundings = false;
            tile.getSurroundings(level);
        }
        if (!(level instanceof ServerLevel server)) {
            tile.doEffects(level);
            return;
        }
        if (tile.count % (tile.crafting ? 20 : 100) == 0 && tile.active && !tile.validLocation()) {
            tile.active = false;
            tile.sync();
            return;
        }
        if (!tile.active) {
            return;
        }
        if (tile.crafting) {
            if (tile.count % tile.countDelay == 0) {
                tile.craftCycle(server);
                tile.setChanged();
            }
        } else if (tile.stability < STABILITY_CAP && tile.count % Math.max(5, tile.countDelay) == 0) {
            tile.stability = Math.min(STABILITY_CAP, tile.stability + Math.max(0.1F, tile.stabilityReplenish));
            tile.sync();
        }
    }

    private Block blockAt(int x, int y, int z) {
        return this.level.getBlockState(this.worldPosition.offset(x, y, z)).getBlock();
    }

    /** The pedestal two blocks below, between four pillars. */
    public boolean validLocation() {
        return this.blockAt(0, -2, 0) instanceof BlockPedestal
                && this.blockAt(1, -2, 1) instanceof BlockPillar && this.blockAt(-1, -2, 1) instanceof BlockPillar
                && this.blockAt(1, -2, -1) instanceof BlockPillar && this.blockAt(-1, -2, -1) instanceof BlockPillar;
    }

    private boolean hasPillars(Block pillar) {
        return this.blockAt(1, -2, 1) == pillar && this.blockAt(-1, -2, 1) == pillar
                && this.blockAt(1, -2, -1) == pillar && this.blockAt(-1, -2, -1) == pillar;
    }

    @Override
    public void onCasterRightClick(Level level, ItemStack caster, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        if (level.isClientSide()) {
            this.checkSurroundings |= this.active && !this.crafting;
        } else if (this.active && !this.crafting) {
            this.craftingStart((ServerLevel) level, player);
        } else if (!this.active && this.validLocation()) {
            this.active = true;
            this.playSound(ModSounds.CRAFTSTART.get(), 0.5F, 1.0F);
            this.sync();
        }
    }

    private void playSound(SoundEvent sound, float volume, float pitch) {
        this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    // ------------------------------------------------------------------ crafting

    private @Nullable TilePedestal centralPedestal() {
        return this.level.getBlockEntity(this.worldPosition.below(2)) instanceof TilePedestal pedestal ? pedestal : null;
    }

    private void craftingStart(ServerLevel level, Player player) {
        if (!this.validLocation()) {
            this.active = false;
            this.sync();
            return;
        }
        this.getSurroundings(level);
        ItemStack input = this.centralPedestal() == null ? ItemStack.EMPTY : this.centralPedestal().getTheItem().copy();
        List<ItemStack> components = new ArrayList<>();
        for (BlockPos pos : this.pedestals) {
            if (level.getBlockEntity(pos) instanceof TilePedestal pedestal && !pedestal.isEmpty()) {
                components.add(pedestal.getTheItem().copy());
            }
        }
        if (input.isEmpty() || components.isEmpty()) {
            return;
        }
        InfusionRecipe.Input recipeInput = new InfusionRecipe.Input(input, components);
        InfusionRecipe recipe = level.recipeAccess().getRecipeFor(ModRecipes.INFUSION_TYPE.get(), recipeInput, level)
                .map(holder -> holder.value()).filter(r -> ThaumcraftCapabilities.knowsResearchStrict(player, r.research())).orElse(null);
        if (recipe == null) {
            return;
        }
        AspectList essentia = new AspectList();
        for (Aspect aspect : recipe.aspects().getAspects()) {
            int amount = (int) (recipe.aspects().getAmount(aspect) * Math.max(0.5F, this.costMult));
            if (amount > 0) {
                essentia.add(aspect, amount);
            }
        }
        this.recipeInput = input;
        this.recipeIngredients = components;
        this.recipeOutput = recipe.assemble(recipeInput);
        this.recipeInstability = recipe.instability();
        this.recipePlayer = player.getUUID();
        this.recipeEssentia = essentia;
        this.itemCount = 0;
        this.crafting = true;
        this.playSound(ModSounds.CRAFTSTART.get(), 0.5F, 1.0F);
        this.sync();
    }

    /** The steadier the altar, the less a difficult recipe can upset it. */
    private float getLossPerCycle() {
        float mod = this.stability > STABILITY_CAP / 2 ? 5.0F : this.stability >= 0.0F ? 6.0F : this.stability > -25.0F ? 7.0F : 8.0F;
        return this.recipeInstability / mod;
    }

    private void craftCycle(ServerLevel level) {
        RandomSource rand = level.getRandom();
        this.stability = Mth.clamp(this.stability - rand.nextFloat() * this.getLossPerCycle() + this.stabilityReplenish, -100.0F, STABILITY_CAP);
        TilePedestal central = this.centralPedestal();
        boolean valid = central != null && ItemStack.isSameItemSameComponents(central.getTheItem(), this.recipeInput);
        if (!valid || this.stability < 0.0F && rand.nextInt(1500) <= Math.abs(this.stability)) {
            this.instabilityEvent(level, rand.nextInt(24));
            this.stability += 5.0F + rand.nextFloat() * 5.0F;
            for (ServerPlayer near : level.getEntitiesOfClass(ServerPlayer.class, new AABB(this.worldPosition).inflate(10.0))) {
                if (ResearchManager.addResearch(near, "!INSTABILITY")) {
                    ResearchManager.purpleMessage(near, "got.instability");
                }
            }
            if (valid) {
                return;
            }
        }
        if (!valid) {
            this.playSound(ModSounds.CRAFTFAIL.get(), 1.0F, 0.6F);
            this.craftingEnd();
        } else if (this.recipeEssentia.visSize() > 0) {
            this.drainEssentia(level);
        } else if (this.recipeIngredients.isEmpty()) {
            this.craftingFinish(level, central);
        } else {
            this.drainItem(level, rand);
        }
    }

    private void drainEssentia(ServerLevel level) {
        for (Aspect aspect : this.recipeEssentia.getAspects()) {
            if (this.recipeEssentia.getAmount(aspect) <= 0) {
                continue;
            }
            if (EssentiaHandler.drainEssentia(level, this.worldPosition, aspect, ESSENTIA_RANGE)) {
                this.recipeEssentia.reduce(aspect, 1);
                this.sync();
                return;
            }
            this.stability -= 0.25F;
        }
        this.checkSurroundings = true;
        this.sync();
    }

    private void drainItem(ServerLevel level, RandomSource rand) {
        for (int a = 0; a < this.recipeIngredients.size(); a++) {
            for (BlockPos pos : this.pedestals) {
                if (!(level.getBlockEntity(pos) instanceof TilePedestal pedestal)
                        || !ItemStack.isSameItemSameComponents(pedestal.getTheItem(), this.recipeIngredients.get(a))) {
                    continue;
                }
                if (this.itemCount == 0) {
                    this.itemCount = 5;
                    this.draining = pos;
                    this.sync();
                } else if (this.itemCount-- <= 1) {
                    ItemStackTemplate remainder = pedestal.getTheItem().getCraftingRemainder();
                    pedestal.setTheItem(remainder == null ? ItemStack.EMPTY : remainder.create());
                    this.recipeIngredients.remove(a);
                    this.draining = null;
                    this.sync();
                }
                return;
            }
            // the item is gone: the altar asks for more essentia until it is back
            Aspect[] aspects = this.recipeEssentia.getAspects();
            if (aspects.length > 0 && rand.nextInt(1 + a) == 0) {
                this.recipeEssentia.add(aspects[rand.nextInt(aspects.length)], 1);
                this.stability -= 0.25F;
                this.sync();
            }
        }
    }

    private void craftingFinish(ServerLevel level, TilePedestal central) {
        ItemStack result = this.recipeOutput.copy();
        ItemStack input = central.getTheItem();
        if (input.isDamaged() && result.isDamageableItem() && !result.isDamaged()) {
            result.setDamageValue((int) (result.getMaxDamage() * ((float) input.getDamageValue() / input.getMaxDamage())));
        }
        central.setTheItem(result);
        Player player = this.recipePlayer == null ? null : level.getPlayerByUUID(this.recipePlayer);
        if (player != null) {
            EventHooks.firePlayerCraftingEvent(player, result, new SimpleContainer(input));
        }
        this.bamf(level, central.getBlockPos().above());
        this.playSound(ModSounds.WAND.get(), 0.5F, 1.0F);
        this.craftingEnd();
    }

    private void craftingEnd() {
        this.crafting = false;
        this.recipeEssentia = new AspectList();
        this.recipeIngredients = new ArrayList<>();
        this.recipeInput = ItemStack.EMPTY;
        this.recipeOutput = ItemStack.EMPTY;
        this.recipeInstability = 0;
        this.draining = null;
        this.sync();
    }

    // ------------------------------------------------------------------ instability

    /** 1.12 inEvWarp: somebody nearby glimpses too much. */
    private void warp(ServerLevel level) {
        List<ServerPlayer> near = level.getEntitiesOfClass(ServerPlayer.class, new AABB(this.worldPosition).inflate(10.0));
        if (near.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        ServerPlayer target = near.get(random.nextInt(near.size()));
        if (random.nextFloat() < 0.25F) {
            WarpEvents.addWarp(target, WarpType.NORMAL, 1);
        } else {
            WarpEvents.addWarp(target, WarpType.TEMPORARY, 2 + random.nextInt(4));
        }
    }

    /** {@code roll}: 0-23, all equally likely. */
    public void instabilityEvent(ServerLevel level, int roll) {
        switch (roll) {
            case 0, 1, 2, 3 -> this.ejectItem(level, 0);
            case 4, 5, 6 -> this.warp(level);
            case 7, 8, 9 -> this.zap(level, false);
            case 10, 11 -> this.zap(level, true);
            case 12, 13 -> this.ejectItem(level, 1);
            case 14, 15 -> this.ejectItem(level, 2);
            case 16 -> this.ejectItem(level, 3);
            case 17 -> this.ejectItem(level, 4);
            case 18, 19 -> this.harm(level, false);
            case 20, 21 -> this.ejectItem(level, 5);
            case 22 -> this.harm(level, true);
            default -> level.explode(null, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5,
                    1.5F + level.getRandom().nextFloat(), Level.ExplosionInteraction.NONE);
        }
    }

    private List<LivingEntity> targets(ServerLevel level, boolean all) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(this.worldPosition).inflate(10.0));
        return all || targets.isEmpty() ? targets : targets.subList(0, 1);
    }

    private void zap(ServerLevel level, boolean all) {
        for (LivingEntity target : this.targets(level, all)) {
            this.arc(level, target.getBoundingBox().getCenter());
            target.hurtServer(level, level.damageSources().magic(), 4 + level.getRandom().nextInt(4));
        }
    }

    private void harm(ServerLevel level, boolean all) {
        for (LivingEntity target : this.targets(level, all)) {
            target.addEffect(level.getRandom().nextBoolean()
                    ? new MobEffectInstance(ModMobEffects.FLUX_TAINT, 120, 0, false, true)
                    : new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 2400, 0, true, true));
        }
    }

    /** 0: thrown off, 1: and goo, 2: and flux, 3 and 4: the same with the item lost, 5: thrown off by an explosion. */
    private void ejectItem(ServerLevel level, int type) {
        RandomSource rand = level.getRandom();
        for (int retries = 0; retries < 25 && !this.pedestals.isEmpty(); retries++) {
            BlockPos pos = this.pedestals.get(rand.nextInt(this.pedestals.size()));
            if (!(level.getBlockEntity(pos) instanceof TilePedestal pedestal) || pedestal.isEmpty()) {
                continue;
            }
            // TODO(inlay): an infusion stabilizer connected to the pedestal could prevent this
            // 1.12 tested "type > 3" here, so the item survives type 3 although goo covers it
            ItemStack item = pedestal.removeTheItem();
            if (type != 4) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
            if (type == 1 || type == 3) {
                // shortcut: 1.12 left a full block of flux goo, which evaporates into about 8 flux; place it once it is ported
                AuraHelper.polluteAura(level, pos, 8.0F, true);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.3F, 1.0F);
            } else if (type == 2 || type == 4) {
                AuraHelper.polluteAura(level, pos, 5 + rand.nextInt(5), true);
            } else if (type == 5) {
                level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F, Level.ExplosionInteraction.NONE);
            }
            this.bamf(level, pos.above());
            this.arc(level, Vec3.atCenterOf(pos.above()));
            return;
        }
    }

    // ------------------------------------------------------------------ surroundings

    private void getSurroundings(Level level) {
        Set<BlockPos> stabilisers = new HashSet<>();
        this.pedestals.clear();
        this.problemBlocks.clear();
        this.cycleTime = 10;
        this.stabilityReplenish = 0.0F;
        this.costMult = 1.0F;
        for (BlockPos pos : BlockPos.betweenClosed(this.worldPosition.offset(-8, -7, -8), this.worldPosition.offset(8, 3, 8))) {
            if (pos.getX() == this.worldPosition.getX() && pos.getZ() == this.worldPosition.getZ()) {
                continue;
            }
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof BlockPedestal) {
                this.pedestals.add(pos.immutable());
            }
            if (block instanceof IInfusionStabiliser || block instanceof AbstractSkullBlock) {
                stabilisers.add(pos.immutable());
            }
        }
        this.checkSymmetry(level, stabilisers);

        if (this.hasPillars(ModBlocks.PILLAR_ANCIENT.get())) {
            this.cycleTime--;
            this.costMult -= 0.1F;
            this.stabilityReplenish -= 0.1F;
        } else if (this.hasPillars(ModBlocks.PILLAR_ELDRITCH.get())) {
            this.cycleTime -= 3;
            this.costMult += 0.05F;
            this.stabilityReplenish += 0.2F;
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                Block below = this.blockAt(x, -3, z);
                if (below == ModBlocks.MATRIX_SPEED.get()) {
                    this.cycleTime--;
                    this.costMult += 0.01F;
                } else if (below == ModBlocks.MATRIX_COST.get()) {
                    this.cycleTime++;
                    this.costMult -= 0.02F;
                }
            }
        }
        this.countDelay = Math.max(1, this.cycleTime / 2);
        for (BlockPos pos : this.pedestals) {
            Block pedestal = level.getBlockState(pos).getBlock();
            if (pedestal == ModBlocks.PEDESTAL_ELDRITCH.get()) {
                this.costMult += 0.0025F;
            } else if (pedestal == ModBlocks.PEDESTAL_ANCIENT.get()) {
                this.costMult -= 0.01F;
            }
        }
    }

    /** Every stabiliser wants the same block across the altar; more pairs of one kind help less and less. */
    private void checkSymmetry(Level level, Set<BlockPos> stabilisers) {
        Map<Block, Integer> pairs = new HashMap<>();
        while (!stabilisers.isEmpty()) {
            BlockPos pos = stabilisers.iterator().next();
            BlockPos opposite = new BlockPos(2 * this.worldPosition.getX() - pos.getX(), pos.getY(), 2 * this.worldPosition.getZ() - pos.getZ());
            stabilisers.remove(pos);
            stabilisers.remove(opposite);
            Block block = stabiliserAt(level, pos);
            float amount = stabilization(level, block, pos);
            Block other = stabiliserAt(level, opposite);
            float otherAmount = stabilization(level, other, opposite);
            if (block != other || amount != otherAmount) {
                this.stabilityReplenish -= Math.max(amount, otherAmount);
                this.problemBlocks.add(pos);
            } else if (block instanceof IInfusionStabiliser stabiliser && stabiliser.hasSymmetryPenalty(level, pos, opposite)) {
                this.stabilityReplenish -= stabiliser.getSymmetryPenalty(level, pos);
                this.problemBlocks.add(pos);
            } else {
                this.stabilityReplenish += (float) (amount * Math.pow(0.75, pairs.merge(block, 1, Integer::sum) - 1));
            }
        }
    }

    /** 1.12 had one block for all heads, on the floor or on a wall. */
    private static Block stabiliserAt(Level level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        return block instanceof AbstractSkullBlock ? Blocks.SKELETON_SKULL : block;
    }

    private static float stabilization(Level level, Block block, BlockPos pos) {
        return block instanceof IInfusionStabiliser stabiliser ? stabiliser.getStabilizationAmount(level, pos) : 0.1F;
    }

    // ------------------------------------------------------------------ effects

    /** 1.12 drawBamf: a puff of smoke. */
    private void bamf(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
    }

    /** TODO(fx): 1.12 drew a lightning bolt (PacketFXBlockArc); here sparks along its way. */
    private void arc(ServerLevel level, Vec3 to) {
        Vec3 from = Vec3.atCenterOf(this.worldPosition);
        int steps = Mth.ceil(from.distanceTo(to) * 3.0);
        for (int i = 0; i <= steps; i++) {
            Vec3 pos = from.lerp(to, (double) i / steps);
            level.sendParticles(ModParticles.spark(level.getRandom()), pos.x, pos.y, pos.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    private void doEffects(Level level) {
        RandomSource rand = level.getRandom();
        BlockPos pos = this.worldPosition;
        if (this.crafting) {
            if (this.craftCount % 65 == 0) {
                level.playLocalSound(pos, this.craftCount == 0 ? ModSounds.INFUSERSTART.get() : ModSounds.INFUSER.get(),
                        SoundSource.BLOCKS, 0.5F, 1.0F, false);
            }
            this.craftCount++;
            level.addParticle(ModParticles.colored(ModParticles.BLOCK_RUNES, 0.5F + rand.nextFloat() * 0.2F, 0.1F, 0.7F + rand.nextFloat() * 0.3F),
                    pos.getX() + 0.5, pos.getY() - 1.5, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
        } else if (this.craftCount > 0) {
            this.craftCount = Mth.clamp(this.craftCount - 2, 0, 50);
        }

        if (this.active) {
            this.startUp += Math.max(this.startUp / 10.0F, 0.001F);
            if (this.startUp > 0.999F) {
                this.startUp = 1.0F;
            }
        } else if (this.startUp > 0.0F) {
            this.startUp -= this.startUp / 10.0F;
            if (this.startUp < 0.001F) {
                this.startUp = 0.0F;
            }
        }

        if (this.draining != null && level.getBlockEntity(this.draining) instanceof TilePedestal pedestal && !pedestal.isEmpty()) {
            this.drawDraining(level, rand, this.draining, pedestal.getTheItem());
        }
        if (this.crafting && this.stability < 0.0F && rand.nextInt(250) <= Math.abs(this.stability)) {
            drawSpark(level, rand, pos);
        }
        if (this.active && !this.problemBlocks.isEmpty() && rand.nextInt(25) == 0) {
            drawSpark(level, rand, this.problemBlocks.get(rand.nextInt(this.problemBlocks.size())));
        }
    }

    private static void drawSpark(Level level, RandomSource rand, BlockPos pos) {
        level.addParticle(ModParticles.spark(rand), pos.getX() + rand.nextFloat(), pos.getY() + rand.nextFloat(), pos.getZ() + rand.nextFloat(), 0.0, 0.0, 0.0);
    }

    /** Crumbs and sparkles of the item fly to the matrix. */
    private void drawDraining(Level level, RandomSource rand, BlockPos from, ItemStack item) {
        boolean sparkle = rand.nextInt(3) == 0;
        boolean block = sparkle || item.getItem() instanceof BlockItem;
        for (int i = 0; i < (sparkle ? 1 : 4); i++) {
            double x = from.getX() + (block ? rand.nextFloat() : 0.4F + rand.nextFloat() * 0.2F);
            double y = from.getY() + (block ? 1.0F + rand.nextFloat() : 1.23F + rand.nextFloat() * 0.2F);
            double z = from.getZ() + (block ? rand.nextFloat() : 0.4F + rand.nextFloat() * 0.2F);
            level.addParticle(sparkle
                            ? ModParticles.sparkle(ARGB.colorFromFloat(1.0F, 0.4F + rand.nextFloat() * 0.2F, 0.2F, 0.6F + rand.nextFloat() * 0.3F))
                            : new ItemParticleOption(ModParticles.INFUSION_ITEM.get(), ItemStackTemplate.fromNonEmptyStack(item)),
                    x, y, z,
                    this.worldPosition.getX() + 0.5 - x, this.worldPosition.getY() - 0.5 - y, this.worldPosition.getZ() + 0.5 - z);
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("active", this.active);
        output.putBoolean("crafting", this.crafting);
        output.putFloat("stability", this.stability);
        output.putInt("recipeinst", this.recipeInstability);
        output.storeNullable("recipeplayer", UUIDUtil.CODEC, this.recipePlayer);
        output.store("aspects", AspectList.CODEC, this.recipeEssentia);
        output.store("recipein", ItemStack.CODEC.listOf(), this.recipeIngredients);
        output.store("recipeinput", ItemStack.OPTIONAL_CODEC, this.recipeInput);
        output.store("recipeout", ItemStack.OPTIONAL_CODEC, this.recipeOutput);
        output.storeNullable("draining", BlockPos.CODEC, this.draining);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.active = input.getBooleanOr("active", false);
        this.crafting = input.getBooleanOr("crafting", false);
        this.stability = input.getFloatOr("stability", 0.0F);
        this.recipeInstability = input.getIntOr("recipeinst", 0);
        this.recipePlayer = input.read("recipeplayer", UUIDUtil.CODEC).orElse(null);
        this.recipeEssentia = input.read("aspects", AspectList.CODEC).orElseGet(AspectList::new);
        this.recipeIngredients = new ArrayList<>(input.read("recipein", ItemStack.CODEC.listOf()).orElse(List.of()));
        this.recipeInput = input.read("recipeinput", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.recipeOutput = input.read("recipeout", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.draining = input.read("draining", BlockPos.CODEC).orElse(null);
    }
}
