package thaumcraft.common.items.casters.foci;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.common.lib.network.fx.FocusImpactPayload;
import thaumcraft.mixin.EnderManAccessor;

/** What the effects of 1.12.2 each did for themselves. */
abstract class FocusEffectBase extends FocusEffect {
    /**
     * 1.12 named the target as the source, so that no shield helped, and pushed it away from the caster. Now only the
     * source pushes, so that is the caster, and shields are told by tag.
     */
    static final ResourceKey<DamageType> THROWN = damageType("focus");
    static final ResourceKey<DamageType> FIRE = damageType("focus_fire");
    static final ResourceKey<DamageType> MAGIC = DamageTypes.INDIRECT_MAGIC;

    private final String key;
    private final String research;
    private final Aspect aspect;

    FocusEffectBase(String key, String research, Aspect aspect) {
        this.key = "thaumcraft." + key;
        this.research = research;
        this.aspect = aspect;
    }

    private static ResourceKey<DamageType> damageType(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, name));
    }

    @Override
    public final String getKey() {
        return this.key;
    }

    @Override
    public final String getResearch() {
        return this.research;
    }

    @Override
    public final Aspect getAspect() {
        return this.aspect;
    }

    static NodeSetting range(String key, String description, int min, int max) {
        return new NodeSetting(key, description, new NodeSetting.NodeSettingIntRange(min, max));
    }

    static NodeSetting silk() {
        return new NodeSetting("silk", "focus.common.silk",
                new NodeSetting.NodeSettingIntList(new int[] {0, 1}, new String[] {"focus.common.no", "focus.common.yes"}));
    }

    static NodeSetting fortune() {
        return new NodeSetting("fortune", "focus.common.fortune",
                new NodeSetting.NodeSettingIntList(new int[] {0, 1, 2, 3, 4}, new String[] {"focus.common.no", "I", "II", "III", "IV"}));
    }

    final ServerLevel level() {
        return (ServerLevel) this.getPackage().world;
    }

    final void impact(Vec3 at) {
        PacketDistributor.sendToPlayersNear(this.level(), null, at.x, at.y, at.z, 64.0, new FocusImpactPayload(at, List.of(this.getKey())));
    }

    final boolean hurt(Entity target, ResourceKey<DamageType> type, float damage) {
        if (target instanceof EnderManAccessor enderMan) {
            for (int i = 0; i < 64 && !enderMan.callTeleport(); i++) {}
            return false;
        }
        Entity caster = this.getPackage().getCaster();
        return target.hurtServer(this.level(), this.level().damageSources().source(type, caster, caster), damage);
    }

    static void castSound(Entity caster, SoundEvent sound, float volume, float pitch) {
        caster.level().playSound(null, caster.blockPosition().above(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    static float gaussian(Entity caster, float spread) {
        return (float) (caster.level().getRandom().nextGaussian() * spread);
    }

    /** Whether the middle of the block is within the radius around the hit. */
    static boolean within(BlockPos pos, HitResult target, float radius) {
        return pos.distToCenterSqr(target.getLocation()) <= radius * radius;
    }
}
