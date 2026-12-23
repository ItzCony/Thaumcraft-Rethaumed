package thaumcraft.common.golems.seals;

import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.seals.ISeal;

/** Port of 1.12.2 ItemSealPlacer, one item for each kind of seal. */
public class ItemSealPlacer extends Item implements ISealDisplayer {
    /** Null for the blank one. */
    private final @Nullable String seal;

    public ItemSealPlacer(@Nullable String seal, Properties properties) {
        super(properties);
        this.seal = seal;
    }

    public static ItemStack getSealStack(String key) {
        Identifier id = Identifier.parse(key).withPrefix("seal_");
        return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (!(context.getLevel() instanceof ServerLevel level) || this.seal == null || player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        ISeal type = SealHandler.createSeal(this.seal);
        if (!player.mayUseItemAt(pos, context.getClickedFace(), stack) || type == null || !type.canPlaceAt(level, pos, context.getClickedFace())) {
            return InteractionResult.FAIL;
        }
        if (SealHandler.addSealEntity(level, pos, context.getClickedFace(), type, player)) {
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }
}
