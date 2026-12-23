package thaumcraft.client.fx;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.lib.network.fx.BlockArcPayload;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;
import thaumcraft.common.lib.network.fx.BlockMistPayload;
import thaumcraft.common.lib.network.fx.BoreDigPayload;
import thaumcraft.common.lib.network.fx.EssentiaSourcePayload;
import thaumcraft.common.lib.network.fx.FocusEffectPayload;
import thaumcraft.common.lib.network.fx.FocusImpactPayload;
import thaumcraft.common.lib.network.fx.InfusionSourcePayload;
import thaumcraft.common.lib.network.fx.PollutePayload;
import thaumcraft.common.lib.network.fx.ScanSourcePayload;
import thaumcraft.common.lib.network.fx.ShieldPayload;
import thaumcraft.common.lib.network.fx.SlashPayload;
import thaumcraft.common.lib.network.fx.SonicPayload;
import thaumcraft.common.lib.network.fx.WispZapPayload;
import thaumcraft.common.lib.network.fx.ZapPayload;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;

/** The client side of the 1.12 PacketFX classes. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
final class EffectPackets {
    /** Streams to start with the next tick, one for each pair of ends and colour (1.12 EssentiaHandler.sourceFX). */
    private static final Map<EssentiaSourcePayload, Integer> STREAMS = new LinkedHashMap<>();
    private static int tickCount;

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        FXDispatcher fx = FXDispatcher.INSTANCE;
        event.register(BlockArcPayload.TYPE, (p, context) -> fx.arcLightning(p.from().x, p.from().y, p.from().z,
                p.to().getX() + 0.5, p.to().getY() + 0.5, p.to().getZ() + 0.5, p.r(), p.g(), p.b(), 0.5F));
        event.register(BlockBamfPayload.TYPE, (p, context) -> {
            Vec3 at = p.at();
            if (p.color().isPresent()) {
                fx.drawBamf(at.x, at.y, at.z, p.color().get(), p.sound(), p.flair(), p.side().orElse(null));
            } else {
                fx.drawBamf(at.x, at.y, at.z, p.sound(), p.flair(), p.side().orElse(null));
            }
        });
        event.register(EssentiaSourcePayload.TYPE, (p, context) -> STREAMS.putIfAbsent(new EssentiaSourcePayload(p.to(), p.from(), p.color(), 0), p.extend()));
        event.register(InfusionSourcePayload.TYPE, (p, context) -> {
            if (context.player().level().getBlockEntity(p.matrix()) instanceof TileInfusionMatrix matrix) {
                matrix.addSourceEffect(p);
            }
        });
        event.register(BlockMistPayload.TYPE, (p, context) -> fx.drawBlockMistParticles(p.pos(), p.color()));
        event.register(ZapPayload.TYPE, (p, context) -> fx.arcBolt(p.source(), p.target(), p.color(), p.width()));
        event.register(FocusEffectPayload.TYPE, (p, context) -> focusParticles(context.player().level(), p.at(), p.effects(), 10, p.motion(), 1.0 / 20.0));
        event.register(FocusImpactPayload.TYPE, (p, context) -> focusParticles(context.player().level(), p.at(), p.effects(), 15, Vec3.ZERO, 0.15));
        event.register(WispZapPayload.TYPE, (p, context) -> {
            Entity source = context.player().level().getEntity(p.source());
            Entity target = context.player().level().getEntity(p.target());
            if (source != null && target != null) {
                Aspect aspect = source instanceof EntityWisp wisp ? wisp.getAspect() : null;
                fx.arcBolt(source.position(), target.position(), aspect == null ? 0xFFFFFF : aspect.getColor(), 0.6F);
            }
        });
        event.register(ShieldPayload.TYPE, (p, context) -> {
            Entity shielded = context.player().level().getEntity(p.source());
            if (shielded != null) {
                shield(shielded, p.target());
            }
        });
        event.register(SonicPayload.TYPE, (p, context) -> {
            Entity source = context.player().level().getEntity(p.source());
            if (source != null) {
                Minecraft.getInstance().particleEngine.add(new FXSonic((ClientLevel) source.level(), source, 10));
            }
        });
        event.register(SlashPayload.TYPE, (p, context) -> {
            Entity source = context.player().level().getEntity(p.source());
            Entity target = context.player().level().getEntity(p.target());
            if (source != null && target != null) {
                fx.drawSlash(source.getX(), source.getY() + source.getBbHeight() / 2.0F, source.getZ(),
                        target.getX(), target.getY() + target.getBbHeight() / 2.0F, target.getZ(), 8);
            }
        });
        event.register(BoreDigPayload.TYPE, (p, context) -> {
            Entity bore = context.player().level().getEntity(p.bore());
            ItemStack block = new ItemStack(context.player().level().getBlockState(p.pos()).getBlock());
            for (int i = 0; bore != null && i < p.delay(); i++) {
                fx.boreDigFx(p.pos(), bore, block, p.delay(), i);
            }
        });
        event.register(ScanSourcePayload.TYPE, (p, context) -> fx.scanOres(p.pos(), p.size()));
        event.register(PollutePayload.TYPE, (p, context) -> {
            for (int i = 0; i < Math.min(40, p.amount()); i++) {
                fx.drawPollutionParticles(p.pos());
            }
        });
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Pre event) {
        tickCount++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            STREAMS.forEach((stream, extend) -> {
                // a matrix sucks it in from below
                BlockPos to = mc.level.getBlockEntity(stream.to()) instanceof TileInfusionMatrix ? stream.to().below() : stream.to();
                FXDispatcher.INSTANCE.essentiaTrailFx(stream.from(), to, tickCount, stream.color(), 0.1F, extend);
            });
        }
        STREAMS.clear();
    }

    private EffectPackets() {}

    /** A dome towards what hit the shield, or from the sides that {@link ShieldPayload} names. */
    private static void shield(Entity shielded, int target) {
        if (target == ShieldPayload.FROM_BELOW || target == ShieldPayload.ALL_AROUND) {
            shield(shielded, 0.0F, 270.0F);
        }
        if (target == ShieldPayload.FROM_ABOVE || target == ShieldPayload.ALL_AROUND) {
            shield(shielded, 0.0F, 90.0F);
        }
        if (target < 0) {
            return;
        }
        Entity attacker = shielded.level().getEntity(target);
        if (attacker == null) {
            shield(shielded, 0.0F, 90.0F);
            return;
        }
        double x = shielded.getX() - attacker.getX();
        double y = shielded.getY(0.5) - attacker.getY(0.5);
        double z = shielded.getZ() - attacker.getZ();
        shield(shielded, (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F, (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z))));
    }

    private static void shield(Entity shielded, float yaw, float pitch) {
        Minecraft.getInstance().particleEngine.add(
                new FXShieldRunes((ClientLevel) shielded.level(), shielded.getX(), shielded.getY(), shielded.getZ(), shielded, 8, yaw, pitch));
    }

    /** @param amount shared by all the effects, but each has at least one */
    private static void focusParticles(Level level, Vec3 at, List<String> effects, int amount, Vec3 motion, double spread) {
        RandomSource random = level.getRandom();
        for (String key : effects) {
            for (int i = Math.max(1, amount / effects.size()); i > 0 && FocusEngine.getElement(key) instanceof FocusEffect effect; i--) {
                effect.renderParticleFX(level, at.x, at.y, at.z, motion.x + random.nextGaussian() * spread, motion.y + random.nextGaussian() * spread,
                        motion.z + random.nextGaussian() * spread);
            }
        }
    }
}
