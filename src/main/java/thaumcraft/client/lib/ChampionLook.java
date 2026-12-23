package thaumcraft.client.lib;

import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.client.renderers.entity.LayerTainted;
import thaumcraft.common.entities.monster.mods.ChampionModifier;

/** The showFX and preRender of the 1.12.2 champion effects. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public record ChampionLook(ChampionModifier modifier, int id) {
    public static final ContextKey<ChampionLook> KEY = new ContextKey<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "champion"));

    @SubscribeEvent
    static void onExtract(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, (mob, state) -> {
            ChampionModifier modifier = mob instanceof PathfinderMob && !mob.isRemoved() ? ChampionModifier.of(mob) : null;
            state.setRenderData(KEY, modifier == null ? null : new ChampionLook(modifier, mob.getId()));
        });
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void onLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : event.getEntityTypes()) {
            if ((EntityRenderer) event.getRenderer(type) instanceof LivingEntityRenderer renderer) {
                renderer.addLayer(new LayerTainted(renderer));
            }
        }
    }

    /** The colour that 1.12 left in OpenGL for the model. */
    public int tint() {
        return switch (this.modifier) {
            case FIERY -> 0xFFFFBFFF; // the blue was 5, so its dark sides were as blue as the bright ones; more than 1 does not fit in here
            case GRIM -> 0xFF999999;
            case VENOMOUS -> 0xFF99FFB2;
            case VAMPIRIC -> 0xFFFFB2B2;
            default -> -1;
        };
    }

    @SubscribeEvent
    static void onTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof PathfinderMob mob && mob.level().isClientSide()) {
            ChampionModifier modifier = ChampionModifier.of(mob);
            if (modifier != null) {
                showFX(mob, modifier);
            }
        }
    }

    private static void showFX(PathfinderMob boss, ChampionModifier modifier) {
        RandomSource random = boss.getRandom();
        FXDispatcher fx = FXDispatcher.INSTANCE;
        float roll = random.nextFloat();
        double x = boss.getBoundingBox().minX + random.nextFloat() * boss.getBbWidth();
        double y = boss.getBoundingBox().minY + random.nextFloat() * boss.getBbHeight();
        double z = boss.getBoundingBox().minZ + random.nextFloat() * boss.getBbWidth();
        switch (modifier) {
            case BOLD -> {
                if (roll < 0.5F) {
                    fx.spark(x, boss.getBoundingBox().minY + random.nextFloat() * boss.getBbHeight() / 3.0F, z, 0.2F,
                            0.3F - random.nextFloat() * 0.1F, 0.0F, 0.8F + random.nextFloat() * 0.2F, 1.0F);
                }
            }
            case SPINED -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.5F + random.nextFloat() * 0.2F, 0.1F + random.nextFloat() * 0.2F,
                            0.1F + random.nextFloat() * 0.2F, 0.7F, false, 704 + random.nextInt(4) * 3, 3, 1, 3, 0, 1.2F + random.nextFloat() * 0.3F, 0.0F, 0);
                }
            }
            case ARMORED -> {
                if (roll < 0.25F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.9F, 0.9F, 0.9F + random.nextFloat() * 0.1F, 0.7F,
                            false, 448, 9, 1, 5 + random.nextInt(4), 0, 0.6F + random.nextFloat() * 0.2F, 0.0F, 0);
                }
            }
            case MIGHTY -> {
                if (roll <= 0.3F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.8F + random.nextFloat() * 0.2F, 0.8F + random.nextFloat() * 0.2F,
                            0.8F + random.nextFloat() * 0.2F, 0.7F, false, 704 + random.nextInt(4) * 3, 3, 1, 4 + random.nextInt(3), 0,
                            1.0F + random.nextFloat() * 0.3F, 0.0F, 0);
                }
            }
            case GRIM -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, -0.02, 0.0, random.nextFloat() * 0.2F, random.nextFloat() * 0.2F, random.nextFloat() * 0.2F, 0.8F,
                            false, 640, 10, 1, 8 + random.nextInt(4), 0, 0.6F + random.nextFloat() * 0.4F, 0.0F, 0);
                }
            }
            case WARDED -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.5F + random.nextFloat() * 0.1F, 0.5F + random.nextFloat() * 0.1F,
                            0.5F + random.nextFloat() * 0.1F, 0.6F, true, 69, 4, 1, 4 + random.nextInt(4), 0, 0.8F + random.nextFloat() * 0.3F, 0.0F, 0);
                }
            }
            case WARPED -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.8F + random.nextFloat() * 0.2F, 0.0F, 0.9F + random.nextFloat() * 0.1F, 0.7F,
                            true, 264, 8, 1, 10 + random.nextInt(4), 0, 0.6F + random.nextFloat() * 0.4F, 0.0F, 0);
                }
            }
            case UNDYING -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.03, 0.0, 0.1F + random.nextFloat() * 0.1F, 0.8F + random.nextFloat() * 0.2F,
                            0.1F + random.nextFloat() * 0.1F, 0.9F, true, 69, 4, 1, 4 + random.nextInt(4), 0, 0.5F + random.nextFloat() * 0.2F, 0.0F, 0);
                }
            }
            case FIERY -> fx.drawGenericParticles(x, y, z, 0.0, 0.03, 0.0, 0.9F + random.nextFloat() * 0.1F, 1.0F, 1.0F, 0.7F,
                    false, 640, 10, 1, 8 + random.nextInt(4), 0, 0.7F + random.nextFloat() * 0.2F, 0.0F, 0);
            case SICKLY -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, -0.02, 0.0, 0.2F, 0.6F + random.nextFloat() * 0.1F, 0.2F + random.nextFloat() * 0.1F, 0.5F,
                            false, 1, 4, 2, 5 + random.nextInt(4), 0, 0.9F + random.nextFloat() * 0.3F, 0.0F, 0);
                }
            }
            case VENOMOUS -> {
                if (roll < 0.5F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.02, 0.0, 0.2F, 0.6F + random.nextFloat() * 0.1F, 0.2F + random.nextFloat() * 0.1F, 0.7F,
                            false, 579, 4, 1, 8 + random.nextInt(4), 0, 0.5F + random.nextFloat() * 0.2F, 0.5F, 0);
                }
            }
            case VAMPIRIC -> {
                if (roll <= 0.2F) {
                    fx.drawGenericParticles(x, y, z, 0.0, 0.0, 0.0, 0.9F + random.nextFloat() * 0.1F, 0.0F, 0.0F, 0.9F,
                            false, 579, 4, 1, 4 + random.nextInt(4), 0, 0.5F + random.nextFloat() * 0.2F, 0.0F, 0);
                }
            }
            case INFESTED -> {
                if (roll < 0.5F) {
                    fx.slimeJumpFX(boss, 0);
                }
            }
            case TAINTED -> fx.drawGenericParticles(x, y, z, 0.0, -0.01, 0.0, 0.1F + random.nextFloat() * 0.2F, 0.0F, 0.1F + random.nextFloat() * 0.1F, 0.25F,
                    false, 1, 5, 1, 6 + random.nextInt(6), 0, 2.0F + random.nextFloat(), 0.5F, 1);
        }
    }
}
