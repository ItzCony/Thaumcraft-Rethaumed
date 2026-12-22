package thaumcraft.init;

import java.util.function.Supplier;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.api.capabilities.PlayerWarp;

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
            AttachmentType.builder(() -> new PlayerWarp()).serialize(PlayerWarp.CODEC).copyOnDeath().build());

    private ModAttachments() {}
}
