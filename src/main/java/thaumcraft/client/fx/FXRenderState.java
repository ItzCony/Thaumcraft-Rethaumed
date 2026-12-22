package thaumcraft.client.fx;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Particles made of quads of any shape; the vanilla state, which draws them, only knows squares. All are translucent. */
class FXRenderState extends QuadParticleRenderState {
    private static final class Vertices {
        /** x, y, z relative to the camera, u, v. */
        private final FloatArrayList floats = new FloatArrayList();
        /** Colour, light. */
        private final IntArrayList ints = new IntArrayList();
    }

    private final Map<SingleQuadParticle.Layer, Vertices> layers = new LinkedHashMap<>();
    private int count;

    void vertex(SingleQuadParticle.Layer layer, Vector3f at, float u, float v, int color) {
        this.vertex(layer, at, u, v, color, LightCoordsUtil.FULL_BRIGHT);
    }

    void vertex(SingleQuadParticle.Layer layer, Vector3f at, float u, float v, int color, int light) {
        Vertices vertices = this.layers.computeIfAbsent(layer, key -> new Vertices());
        vertices.floats.add(at.x);
        vertices.floats.add(at.y);
        vertices.floats.add(at.z);
        vertices.floats.add(u);
        vertices.floats.add(v);
        vertices.ints.add(color);
        vertices.ints.add(light);
        this.count++;
    }

    @Override
    public void clear() {
        this.layers.clear();
        this.count = 0;
    }

    @Override
    public boolean isEmpty() {
        return this.count == 0;
    }

    @Override
    public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
        if (!this.isEmpty()) {
            collector.submitParticleGroup(this);
        }
    }

    @Override
    public @Nullable PreparedBuffers prepare(ParticleFeatureRenderer.ParticleBufferCache cache, boolean translucent) {
        if (!translucent || this.isEmpty()) {
            return null;
        }
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(this.count * DefaultVertexFormat.PARTICLE.getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            Map<SingleQuadParticle.Layer, PreparedLayer> prepared = new LinkedHashMap<>();
            int offset = 0;
            for (Map.Entry<SingleQuadParticle.Layer, Vertices> entry : this.layers.entrySet()) {
                FloatArrayList f = entry.getValue().floats;
                IntArrayList n = entry.getValue().ints;
                int vertices = n.size() / 2;
                for (int i = 0; i < vertices; i++) {
                    builder.addVertex(f.getFloat(i * 5), f.getFloat(i * 5 + 1), f.getFloat(i * 5 + 2))
                            .setUv(f.getFloat(i * 5 + 3), f.getFloat(i * 5 + 4)).setColor(n.getInt(i * 2)).setLight(n.getInt(i * 2 + 1));
                }
                // loads the texture on first use, which is not possible any more while drawing
                Minecraft.getInstance().getTextureManager().getTexture(entry.getKey().textureAtlasLocation());
                prepared.put(entry.getKey(), new PreparedLayer(offset, vertices / 4 * 6));
                offset += vertices;
            }
            try (MeshData mesh = builder.buildOrThrow()) {
                cache.write(mesh.vertexBuffer());
                RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS).getBuffer(mesh.drawState().indexCount());
                return new PreparedBuffers(mesh.drawState().indexCount(), RenderSystem.getDynamicUniforms()
                        .writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f()), prepared);
            }
        }
    }
}
