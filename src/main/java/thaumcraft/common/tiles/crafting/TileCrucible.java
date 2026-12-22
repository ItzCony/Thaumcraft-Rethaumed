package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 TileCrucible. Holds up to 1000 mB of water; heated from below (see {@link #HEAT_SOURCES}) it
 * dissolves dropped items into aspects, or turns a catalyst into the output of a matching {@link CrucibleRecipe}.
 * Aspects above 500 boil over, and every 5 s one aspect evaporates; both pollute the aura with flux.
 */
public class TileCrucible extends TileThaumcraft implements IAspectContainer {
    /** 1.12: Material.LAVA / Material.FIRE / nitor / magma below the crucible. Datapack-extensible. */
    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "crucible_heat_sources"));
    public static final int MAX_TAGS = 500;
    public static final int CAPACITY = 1000;
    public static final int BOIL_HEAT = 150;

    public short heat;
    public AspectList aspects = new AspectList();
    /** Pipes may fill and empty it too. */
    public final FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, CAPACITY) {
        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.is(Fluids.WATER);
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            if (TileCrucible.this.level != null && !TileCrucible.this.level.isClientSide()) {
                TileCrucible.this.sync();
            }
        }
    };
    private long counter = -100L;
    /** 1.12 kept this counter on the Block, i.e. shared by every crucible in the game. */
    public int hurtDelay;

    public TileCrucible(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUCIBLE.get(), pos, state);
    }

    public int getWater() {
        return this.tank.getAmountAsInt(0);
    }

    public boolean isBoiling() {
        return this.heat > BOIL_HEAT && this.getWater() > 0;
    }

    public void setWater(int amount) {
        this.tank.set(0, amount == 0 ? FluidResource.EMPTY : FluidResource.of(Fluids.WATER), amount);
    }

    // ------------------------------------------------------------------ aspects: only to look at (1.12 IAspectContainer)

    @Override
    public AspectList getAspects() {
        return this.aspects;
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        return 0;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return 0;
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileCrucible tile) {
        tile.counter++;
        if (tile.getWater() > 0) {
            if (!level.getBlockState(pos.below()).is(HEAT_SOURCES)) {
                if (tile.heat > 0) {
                    tile.heat--;
                    if (tile.heat == 149) {
                        tile.sync();
                    }
                }
            } else if (tile.heat < 200) {
                int prevheat = tile.heat;
                tile.heat++;
                if (prevheat < 151 && tile.heat >= 151) {
                    tile.sync();
                }
            }
        } else if (tile.heat > 0) {
            tile.heat--;
        }
        if (tile.aspects.visSize() > MAX_TAGS) {
            tile.spillRandom();
        }
        if (tile.counter >= 100L) {
            tile.spillRandom();
            tile.counter = 0L;
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileCrucible tile) {
        if (tile.getWater() > 0) {
            tile.drawEffects(level);
        }
    }

    private void drawEffects(Level level) {
        RandomSource rand = level.getRandom();
        BlockPos pos = this.worldPosition;
        FXDispatcher fx = FXDispatcher.INSTANCE;
        if (this.heat > BOIL_HEAT) {
            fx.crucibleFroth(pos.getX() + 0.2F + rand.nextFloat() * 0.6F, pos.getY() + this.getFluidHeight(), pos.getZ() + 0.2F + rand.nextFloat() * 0.6F);
            if (this.aspects.visSize() > MAX_TAGS) {
                for (int a = 0; a < 2; a++) {
                    fx.crucibleFrothDown(pos.getX(), pos.getY() + 1, pos.getZ() + rand.nextFloat());
                    fx.crucibleFrothDown(pos.getX() + 1, pos.getY() + 1, pos.getZ() + rand.nextFloat());
                    fx.crucibleFrothDown(pos.getX() + rand.nextFloat(), pos.getY() + 1, pos.getZ());
                    fx.crucibleFrothDown(pos.getX() + rand.nextFloat(), pos.getY() + 1, pos.getZ() + 1);
                }
            }
        }
        if (rand.nextInt(6) == 0 && this.aspects.size() > 0) {
            int color = this.aspects.getAspects()[rand.nextInt(this.aspects.size())].getColor();
            int x = 5 + rand.nextInt(22);
            int y = 5 + rand.nextInt(22);
            fx.crucibleBubble(pos.getX() + x / 32.0F + 0.015625F, pos.getY() + 0.05F + this.getFluidHeight(), pos.getZ() + y / 32.0F + 0.015625F,
                    ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
        }
    }

    // ------------------------------------------------------------------ smelting

    /** Items thrown in by {@code entity}'s thrower; called by the block while the crucible boils. */
    public void attemptSmelt(ItemEntity entity) {
        Player player = entity.getOwner() instanceof Player p ? p : null;
        ItemStack res = this.attemptSmelt(entity.getItem(), player);
        if (res.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(res);
        }
    }

    /** 1.12 attemptSmelt: returns what is left of {@code item} (empty when everything was used). */
    public ItemStack attemptSmelt(ItemStack item, @Nullable Player player) {
        if (!(this.level instanceof ServerLevel level)) {
            return item;
        }
        boolean bubble = false;
        boolean craftDone = false;
        int stacksize = item.getCount();
        // 1.12 quirk kept: the loop bound shrinks as items are used, so a stack is consumed over several ticks
        for (int a = 0; a < stacksize; a++) {
            CrucibleRecipe rc = ThaumcraftCraftingManager.findMatchingCrucibleRecipe(level, player, this.aspects, item);
            if (rc != null && this.getWater() > 0) {
                ItemStack out = rc.getRecipeOutput();
                EventHooks.firePlayerCraftingEvent(player, out, new SimpleContainer(item));
                this.aspects = rc.removeMatching(this.aspects);
                this.setWater(Math.max(0, this.getWater() - 50));
                this.ejectItem(out);
                craftDone = true;
                stacksize--;
                this.counter = -250L;
            } else {
                AspectList ot = ThaumcraftCraftingManager.getObjectTags(item);
                if (ot != null && ot.size() != 0) {
                    for (Aspect tag : ot.getAspects()) {
                        this.aspects.add(tag, ot.getAmount(tag));
                    }
                    bubble = true;
                    stacksize--;
                    this.counter = -150L;
                }
            }
        }
        Block block = this.getBlockState().getBlock();
        if (bubble) {
            level.playSound(null, this.worldPosition, ModSounds.BUBBLE.get(), SoundSource.BLOCKS, 0.2F, 1.0F + level.getRandom().nextFloat() * 0.4F);
            this.sync();
            level.blockEvent(this.worldPosition, block, 2, 1);
        }
        if (craftDone) {
            this.sync();
            level.blockEvent(this.worldPosition, block, 99, 0);
        }
        this.setChanged();
        return stacksize <= 0 ? ItemStack.EMPTY : item.copyWithCount(stacksize);
    }

    /** The result pops up out of the crucible and hovers there. */
    public void ejectItem(ItemStack items) {
        if (this.level == null) {
            return;
        }
        RandomSource rand = this.level.getRandom();
        boolean first = true;
        do {
            ItemStack spitout = items.split(Math.min(items.getCount(), items.getMaxStackSize()));
            EntitySpecialItem entityitem = new EntitySpecialItem(this.level, this.worldPosition.getX() + 0.5F, this.worldPosition.getY() + 0.71F,
                    this.worldPosition.getZ() + 0.5F, spitout);
            entityitem.setDeltaMovement(first ? 0.0 : (rand.nextFloat() - rand.nextFloat()) * 0.01F, 0.075F,
                    first ? 0.0 : (rand.nextFloat() - rand.nextFloat()) * 0.01F);
            this.level.addFreshEntity(entityitem);
            first = false;
        } while (!items.isEmpty());
    }

    public float getFluidHeight() {
        float base = 0.3F + 0.5F * ((float) this.getWater() / CAPACITY);
        float out = base + this.aspects.visSize() / 500.0F * (1.0F - base);
        if (out > 1.0F) {
            out = 1.001F;
        }
        if (out == 1.0F) {
            out = 0.9999F;
        }
        return out;
    }

    public void spillRandom() {
        if (this.level == null || this.aspects.size() == 0) {
            return;
        }
        Aspect[] list = this.aspects.getAspects();
        Aspect tag = list[this.level.getRandom().nextInt(list.length)];
        this.aspects.remove(tag, 1);
        AuraHelper.polluteAura(this.level, this.worldPosition, tag == Aspect.FLUX ? 1.0F : 0.25F, true);
        this.sync();
    }

    /** Empty everything into the aura (sneak + empty hand, or the crucible being broken). */
    public void spillRemnants() {
        if (this.level == null) {
            return;
        }
        int vs = this.aspects.visSize();
        if (this.getWater() > 0 || vs > 0) {
            this.setWater(0);
            AuraHelper.polluteAura(this.level, this.worldPosition, vs * 0.25F, true);
            int f = this.aspects.getAmount(Aspect.FLUX);
            if (f > 0) {
                AuraHelper.polluteAura(this.level, this.worldPosition, f * 0.75F, false);
            }
            this.aspects = new AspectList();
            this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 2, 5);
            this.sync();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level instanceof ServerLevel) {
            this.spillRemnants();
        }
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ client events (1.12 receiveClientEvent)

    @Override
    public boolean triggerEvent(int id, int param) {
        Level level = this.level;
        if (level == null) {
            return super.triggerEvent(id, param);
        }
        BlockPos pos = this.worldPosition;
        if (id == 99) {
            // crafted: puff above the crucible
            if (level.isClientSide()) {
                FXDispatcher.INSTANCE.drawBamf(pos.getX() + 0.5, pos.getY() + 1.25F, pos.getZ() + 0.5, true, true, Direction.UP);
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModSounds.SPILL.get(), SoundSource.BLOCKS, 0.2F, 1.0F, false);
            }
            return true;
        } else if (id == 1) {
            if (level.isClientSide()) {
                FXDispatcher.INSTANCE.drawBamf(pos.above(), true, true, Direction.UP);
            }
            return true;
        } else if (id == 2) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModSounds.SPILL.get(), SoundSource.BLOCKS, 0.2F, 1.0F, false);
            if (level.isClientSide()) {
                for (int q = 0; q < 10; q++) {
                    FXDispatcher.INSTANCE.crucibleBoil(pos, this, param);
                }
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    // ------------------------------------------------------------------ persistence / sync

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putShort("Heat", this.heat);
        output.putInt("Water", this.getWater());
        output.store("Aspects", AspectList.CODEC, this.aspects);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.heat = (short) input.getShortOr("Heat", (short) 0);
        this.setWater(Math.clamp(input.getIntOr("Water", 0), 0, CAPACITY));
        this.aspects = input.read("Aspects", AspectList.CODEC).orElseGet(AspectList::new);
    }

    public int comparatorSignal() {
        float r = this.aspects.visSize() / 500.0F;
        return (int) Math.floor(r * 14.0F) + (this.aspects.visSize() > 0 ? 1 : 0);
    }

}
