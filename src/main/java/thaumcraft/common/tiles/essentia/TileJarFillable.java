package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 TileJarFillable and TileJarFillableVoid. TODO(tubes): suction and filling from a tube above. */
public class TileJarFillable extends TileEssentiaStorage implements IAspectSource {
    public static final int CAPACITY = 250;
    /** Closed with a jar brace: tubes no longer take essentia out. */
    public boolean blocked;

    public TileJarFillable(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JAR.get(), pos, state, CAPACITY);
    }

    @Override
    public boolean isBlocked() {
        return this.blocked;
    }

    @Override
    public void setAspects(AspectList aspects) {
        if (aspects.size() > 0) {
            this.aspect = aspects.getAspectsSortedByAmount()[0];
            this.amount = aspects.getAmount(this.aspect);
        }
    }

    /** The void jar swallows what does not fit; 1 in 250 overflows leaks a point of flux. */
    @Override
    public int addToContainer(Aspect tag, int am) {
        int left = super.addToContainer(tag, am);
        if (left > 0 && tag == this.aspect && this.getBlockState().is(ModBlocks.JAR_VOID)) {
            if (this.level != null && this.level.getRandom().nextInt(250) == 0) {
                AuraHelper.polluteAura(this.level, this.worldPosition, 1.0F, true);
            }

            return 0;
        }

        return left;
    }

    // ------------------------------------------------------------------ jar item

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.aspect != null && this.amount > 0) {
            components.set(ModDataComponents.ASPECTS, new AspectList().add(this.aspect, this.amount));
        }

        components.set(ModDataComponents.ASPECT_FILTER, this.aspectFilter);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.aspectFilter = components.get(ModDataComponents.ASPECT_FILTER);
        AspectList aspects = components.get(ModDataComponents.ASPECTS);
        if (aspects != null && aspects.size() > 0) {
            this.aspect = aspects.getAspectsSortedByAmount()[0];
            this.amount = Math.min(aspects.getAmount(this.aspect), CAPACITY);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("blocked", this.blocked);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.blocked = input.getBooleanOr("blocked", false);
    }
}
