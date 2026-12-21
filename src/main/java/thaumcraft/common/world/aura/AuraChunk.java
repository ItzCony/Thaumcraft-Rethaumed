package thaumcraft.common.world.aura;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Port of 1.12.2 AuraChunk: the vis / flux pool of one chunk.
 * Stored as a NeoForge chunk data attachment (replaces the "Thaumcraft" compound written in ChunkDataEvent.Save),
 * with the same keys: base (short), vis (float), flux (float).
 */
public final class AuraChunk {
    public static final MapCodec<AuraChunk> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.SHORT.fieldOf("base").forGetter(AuraChunk::getBase),
            Codec.FLOAT.fieldOf("vis").forGetter(AuraChunk::getVis),
            Codec.FLOAT.fieldOf("flux").forGetter(AuraChunk::getFlux)
    ).apply(i, AuraChunk::new));

    private short base;
    private float vis;
    private float flux;

    /** Runtime only: set while the chunk is loaded, so changes can flag the chunk for saving. */
    @Nullable ChunkPos loc;
    @Nullable LevelChunk owner;

    public AuraChunk(short base, float vis, float flux) {
        this.base = base;
        this.vis = vis;
        this.flux = flux;
    }

    public short getBase() { return base; }
    public float getVis() { return vis; }
    public float getFlux() { return flux; }

    public void setBase(short base) { this.base = base; markDirty(); }

    /** 1.12: vis capped at 32766. */
    public void setVis(float vis) { this.vis = Math.min(32766.0F, Math.max(0.0F, vis)); markDirty(); }

    /** 1.12: flux capped at 32766. */
    public void setFlux(float flux) { this.flux = Math.min(32766.0F, Math.max(0.0F, flux)); markDirty(); }

    private void markDirty() {
        if (owner != null) owner.markUnsaved();
    }
}
