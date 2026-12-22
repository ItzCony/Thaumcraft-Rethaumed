package thaumcraft.common.blocks.misc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockEffect "effect_shock" and "effect_sap": sparks in the air that hurt, or wither and slow. */
public class BlockEffect extends Block {
    private static final MapCodec<BlockEffect> CODEC = simpleCodec(BlockEffect::new);

    public BlockEffect(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (state.is(ModBlocks.EFFECT_SHOCK)) {
            entity.hurtServer(server, level.damageSources().magic(), 1.0F);
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 0, true, true));
            }
            if (level.getRandom().nextInt(100) == 0) {
                level.removeBlock(pos, false);
            }
        } else if (entity instanceof LivingEntity living && !(entity instanceof IEldritchMob) && !living.hasEffect(MobEffects.WITHER)) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0, true, true));
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, true, true));
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 1, true, true));
        }
    }

    /** Also where a scheduled tick ends it. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.tick(state, level, pos, random);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        float height = random.nextFloat() * 0.33F;
        double x = pos.getX() + random.nextFloat();
        double y = pos.getY() + 0.1515F + height / 2.0F;
        double z = pos.getZ() + random.nextFloat();
        if (state.is(ModBlocks.EFFECT_SHOCK)) {
            FXDispatcher.INSTANCE.spark(x, y, z, 3.0F + height * 6.0F, 0.65F + random.nextFloat() * 0.1F, 1.0F, 1.0F, 0.8F);
        } else {
            FXDispatcher.INSTANCE.spark(x, y, z, 3.0F + height * 6.0F, 0.3F - random.nextFloat() * 0.1F, 0.0F, 0.5F + random.nextFloat() * 0.2F, 1.0F);
        }
        if (random.nextInt(50) == 0) {
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), ModSounds.JACOBS.get(), SoundSource.AMBIENT, 0.25F,
                    1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F, false);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
