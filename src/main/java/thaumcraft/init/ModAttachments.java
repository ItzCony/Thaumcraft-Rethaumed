package thaumcraft.init;

import java.util.function.Supplier;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import thaumcraft.Thaumcraft;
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

    private ModAttachments() {}
}
