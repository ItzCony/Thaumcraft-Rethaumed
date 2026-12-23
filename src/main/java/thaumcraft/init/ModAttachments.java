package thaumcraft.init;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.common.container.BaublesContainer;
import thaumcraft.common.entities.monster.mods.ChampionModifier;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.world.aura.AuraChunk;

/** Data attachments replacing 1.12.2 chunk / entity NBT. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Thaumcraft.MODID);

    /**
     * Chunk aura (1.12 chunk NBT Thaumcraft.base/vis/flux). The default value is only a placeholder:
     * AuraHandler checks hasData first and generates a real value from the biomes.
     */
    public static final Supplier<AttachmentType<AuraChunk>> AURA = ATTACHMENT_TYPES.register("aura",
            () -> AttachmentType.builder(() -> new AuraChunk((short) 0, 0.0F, 0.0F)).serialize(AuraChunk.CODEC).build());

    /** 1.12 IPlayerKnowledge capability. Only the player it belongs to hears about it. */
    public static final Supplier<AttachmentType<PlayerKnowledge>> KNOWLEDGE = ATTACHMENT_TYPES.register("knowledge", () ->
            AttachmentType.builder(() -> new PlayerKnowledge()).serialize(PlayerKnowledge.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, PlayerKnowledge.STREAM_CODEC).build());

    /** 1.12 IPlayerWarp capability. */
    public static final Supplier<AttachmentType<PlayerWarp>> WARP = ATTACHMENT_TYPES.register("warp", () ->
            AttachmentType.builder(() -> new PlayerWarp()).serialize(PlayerWarp.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, PlayerWarp.STREAM_CODEC).build());

    /** See {@link thaumcraft.common.lib.potions.Incurable}. */
    public static final Supplier<AttachmentType<Set<Holder<MobEffect>>>> INCURABLE = ATTACHMENT_TYPES.register("incurable", () ->
            AttachmentType.<Set<Holder<MobEffect>>>builder(() -> Set.of())
                    .serialize(MobEffect.CODEC.listOf().<Set<Holder<MobEffect>>>xmap(Set::copyOf, List::copyOf).fieldOf("effects")).build());

    /** The values of {@link ModConfig#REGEN_KEY} this chunk was generated with. */
    public static final Supplier<AttachmentType<Set<String>>> REGENERATED = ATTACHMENT_TYPES.register("regenerated", () ->
            AttachmentType.<Set<String>>builder(() -> Set.of())
                    .serialize(Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf).fieldOf("keys")).build());

    /** The bauble slots, a part of the player in the mod Baubles. */
    public static final Supplier<AttachmentType<BaublesContainer>> BAUBLES = ATTACHMENT_TYPES.register("baubles", () ->
            AttachmentType.builder(BaublesContainer::new).serialize(BaublesContainer.CODEC).copyOnDeath().sync(BaublesContainer.SYNC).build());

    /** 1.12 attribute tc.mobmod: the number of a {@link thaumcraft.common.entities.monster.mods.ChampionModifier}, or whether it is none. */
    public static final Supplier<AttachmentType<Integer>> CHAMPION = ATTACHMENT_TYPES.register("champion", () ->
            AttachmentType.builder(() -> ChampionModifier.UNDECIDED).serialize(Codec.INT.fieldOf("modifier")).sync(ByteBufCodecs.VAR_INT).build());

    /** The golem seals on the blocks of a chunk, a list to be changed in place. */
    public static final Supplier<AttachmentType<List<SealEntity>>> SEALS = ATTACHMENT_TYPES.register("seals", () ->
            AttachmentType.<List<SealEntity>>builder(() -> new ArrayList<>()).serialize(new IAttachmentSerializer<List<SealEntity>>() {
                @Override
                public List<SealEntity> read(IAttachmentHolder holder, ValueInput input) {
                    List<SealEntity> seals = new ArrayList<>();
                    for (ValueInput child : input.childrenListOrEmpty("seals")) {
                        SealEntity seal = SealEntity.create(child);
                        if (seal != null) {
                            seals.add(seal);
                        }
                    }
                    return seals;
                }

                @Override
                public boolean write(List<SealEntity> seals, ValueOutput output) {
                    ValueOutput.ValueOutputList list = output.childrenList("seals");
                    seals.forEach(seal -> seal.write(list.addChild()));
                    return !seals.isEmpty();
                }
            }).build());

    private ModAttachments() {}
}
