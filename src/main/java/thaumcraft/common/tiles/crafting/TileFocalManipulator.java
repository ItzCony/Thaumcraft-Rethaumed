package thaumcraft.common.tiles.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.ticks.ContainerSingleItem;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 TileFocalManipulator: puts the elements of a plan into a focus, for crystals, levels and a lot of vis.
 * While nothing is being made the plan belongs to the client that has the GUI open, so it is sent there only with the chunk.
 */
public class TileFocalManipulator extends TileThaumcraft implements ContainerSingleItem.BlockContainerSingleItem, MenuProvider {
    public static final int MAX_NAME = 50;
    private static final int EVENT_DRAIN = 5;

    private ItemStack focus = ItemStack.EMPTY;
    public final FocusTree tree = new FocusTree();
    public String focusName = "";
    /** What is still to be drawn from the aura; above 0 while a focus is being made. */
    public float vis;
    /** The crystals that circle above while a focus is being made. */
    public AspectList crystals = new AspectList();
    /** On the client: there is another focus in it, and the GUI has to start a new plan. */
    public boolean doGuiReset;
    private int ticks;

    public TileFocalManipulator(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WAND_WORKBENCH.get(), pos, state);
    }

    // ------------------------------------------------------------------ crafting

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileFocalManipulator tile) {
        if (++tile.ticks % 20 != 0 || tile.vis <= 0.0F) {
            return;
        }
        if (!(tile.focus.getItem() instanceof ItemFocus)) {
            tile.vis = 0.0F;
            tile.sound(ModSounds.WANDFAIL.get(), 0.33F);
            tile.sync();
            return;
        }
        float drained = tile.spendAura(Math.min(20.0F, tile.vis));
        if (drained > 0.0F) {
            level.blockEvent(pos, state.getBlock(), EVENT_DRAIN, 1);
            tile.vis -= drained;
            if (tile.vis <= 0.0F) {
                tile.endCraft();
            }
            tile.sync();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileFocalManipulator tile) {
        if (tile.vis > 0.0F) {
            RandomSource rand = level.getRandom();
            FXDispatcher.INSTANCE.drawGenericParticles(
                    pos.getX() + 0.5 + (rand.nextFloat() - rand.nextFloat()) * 0.3F,
                    pos.getY() + 1.4 + (rand.nextFloat() - rand.nextFloat()) * 0.3F,
                    pos.getZ() + 0.5 + (rand.nextFloat() - rand.nextFloat()) * 0.3F, 0.0, 0.0, 0.0,
                    0.5F + rand.nextFloat() * 0.4F, 1.0F - rand.nextFloat() * 0.4F, 1.0F - rand.nextFloat() * 0.4F, 0.8F,
                    false, 448, 9, 1, 6 + rand.nextInt(5), 0, 0.3F + rand.nextFloat() * 0.3F, 0.0F, 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != EVENT_DRAIN) {
            return super.triggerEvent(id, param);
        }
        if (this.level.isClientSide()) {
            RandomSource rand = this.level.getRandom();
            BlockPos pos = this.worldPosition;
            FXDispatcher.INSTANCE.visSparkle(pos.getX() + rand.nextInt(3) - rand.nextInt(3), pos.getY() + rand.nextInt(3),
                    pos.getZ() + rand.nextInt(3) - rand.nextInt(3), pos.getX(), pos.getY() + 1, pos.getZ(), param);
        }
        return true;
    }

    /** With a workbench charger on top the vis comes from 3x3 chunks. */
    private float spendAura(float amount) {
        if (!this.level.getBlockState(this.worldPosition.above()).is(ModBlocks.ARCANE_WORKBENCH_CHARGER)) {
            return AuraHandler.drainVis(this.level, this.worldPosition, amount, false);
        }
        float left = amount;
        float share = amount / 9.0F;
        for (int x = -1; x <= 1 && left > 0.0F; x++) {
            for (int z = -1; z <= 1 && left > 0.0F; z++) {
                left -= AuraHandler.drainVis(this.level, this.worldPosition.offset(x * 16, 0, z * 16), Math.min(share, left), false);
            }
        }
        return amount - left;
    }

    /** Takes the levels and the crystals, or does nothing. 1.12 kept the levels of who had no crystals. */
    public boolean startCraft(Player player) {
        if (this.vis > 0.0F || !(this.focus.getItem() instanceof ItemFocus item) || !this.tree.isAllowed(player)) {
            return false;
        }
        FocusTree.Cost cost = this.tree.cost();
        if (cost.complexity() > item.getMaxComplexity() || cost.crystals().size() == 0
                || !player.hasInfiniteMaterials() && player.experienceLevel < cost.levels()) {
            return false;
        }
        for (Aspect aspect : cost.crystals().getAspects()) {
            if (!InventoryUtils.isPlayerCarryingAmount(player, crystal(cost.crystals(), aspect), false)) {
                return false;
            }
        }
        for (Aspect aspect : cost.crystals().getAspects()) {
            InventoryUtils.consumePlayerItem(player, crystal(cost.crystals(), aspect), false);
        }
        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-cost.levels());
        }
        this.vis = cost.vis(item.getMaxComplexity());
        this.crystals = cost.crystals();
        this.sound(ModSounds.CRAFTSTART.get(), 1.0F);
        this.sync();
        return true;
    }

    public static ItemStack crystal(AspectList crystals, Aspect aspect) {
        return ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect).copyWithCount(crystals.getAmount(aspect));
    }

    private void endCraft() {
        this.vis = 0.0F;
        this.crystals = new AspectList();
        FocusPackage core = this.tree.generateFocus();
        if (core == null) {
            return;
        }
        ItemStack made = this.focus.copy();
        ItemFocus.setPackage(made, core);
        // as an anvil does it; 1.12 left a focus with an empty name nameless
        if (this.focusName.isBlank()) {
            made.remove(DataComponents.CUSTOM_NAME);
        } else {
            made.set(DataComponents.CUSTOM_NAME, Component.literal(this.focusName));
        }
        this.sound(ModSounds.WAND.get(), 1.0F);
        this.setTheItem(made);
    }

    private void sound(SoundEvent sound, float volume) {
        this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, 1.0F);
    }

    // ------------------------------------------------------------------ inventory

    @Override
    public ItemStack getTheItem() {
        return this.focus;
    }

    /** Another focus ends the work and the plan. */
    @Override
    public void setTheItem(ItemStack stack) {
        boolean other = stack.isEmpty() || !ItemStack.matches(stack, this.focus);
        this.focus = stack;
        if (other) {
            this.tree.clear();
            if (this.level != null && this.level.isClientSide()) {
                this.doGuiReset = true;
            } else {
                this.vis = 0.0F;
                this.crystals = new AspectList();
            }
        }
        this.setChanged();
    }

    /** Taking it out by a hopper leaves the work to fail with the next tick. */
    @Override
    public ItemStack splitTheItem(int count) {
        ItemStack taken = this.focus.split(count);
        this.setChanged();
        return taken;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof ItemFocus;
    }

    @Override
    public BlockEntity getContainerBlockEntity() {
        return this;
    }

    /** The clients draw the focus. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ menu, data

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerFocalManipulator(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("focus", ItemStack.OPTIONAL_CODEC, this.focus);
        output.putFloat("vis", this.vis);
        output.putString("focusName", this.focusName);
        output.store("crystals", AspectList.CODEC, this.crystals);
        output.store("nodes", CompoundTag.CODEC.listOf(), this.tree.serialize());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ItemStack before = this.focus;
        this.focus = input.read("focus", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.vis = input.getFloatOr("vis", 0.0F);
        this.crystals = input.read("crystals", AspectList.CODEC).orElseGet(AspectList::new);
        var nodes = input.read("nodes", CompoundTag.CODEC.listOf());
        if (nodes.isPresent()) {
            this.focusName = input.getStringOr("focusName", "");
            this.tree.deserialize(nodes.get());
        } else if (!ItemStack.matches(before, this.focus)) {
            this.tree.clear();
            this.doGuiReset = true;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this, (tile, registries) -> {
            CompoundTag tag = this.getUpdateTag(registries);
            if (this.vis <= 0.0F) {
                tag.remove("nodes");
            }
            return tag;
        });
    }
}
