package thaumcraft.client.fx;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;

/** What the shields and the scream of 1.12 are drawn on: models/obj/hemis.obj. */
abstract class FXHemisphere extends FXParticle {
    private static final Identifier MODEL = id("models/obj/hemis.obj");
    private static final int LIGHT = 220;

    private record Corner(Vector3f at, float u, float v) {}

    /** Three corners for each face. */
    private static List<Corner> mesh = List.of();

    protected FXHemisphere(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.xd = this.yd = this.zd = 0.0;
        if (mesh.isEmpty()) {
            mesh = loadMesh();
        }
    }

    /** Fifteen pictures, from 1. */
    protected static List<SingleQuadParticle.Layer> frames(String name, Function<Identifier, SingleQuadParticle.Layer> layer) {
        return IntStream.rangeClosed(1, 15).mapToObj(i -> layer.apply(id("textures/models/" + name + i + ".png"))).toList();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static List<Corner> loadMesh() {
        List<Vector3f> points = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<Corner> corners = new ArrayList<>();
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(MODEL)) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] parts = line.trim().split("\\s+");
                switch (parts[0]) {
                    case "v" -> points.add(new Vector3f(Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])));
                    case "vt" -> uvs.add(new float[] {Float.parseFloat(parts[1]), 1.0F - Float.parseFloat(parts[2])});
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] corner = parts[i].split("/");
                            float[] uv = uvs.get(Integer.parseInt(corner[1]) - 1);
                            corners.add(new Corner(points.get(Integer.parseInt(corner[0]) - 1), uv[0], uv[1]));
                        }
                    }
                    default -> {}
                }
            }
        } catch (IOException e) {
            Thaumcraft.LOGGER.error("Could not read {}", MODEL, e);
        }
        return corners;
    }

    protected static void draw(FXRenderState state, SingleQuadParticle.Layer layer, Matrix4f pose, int color) {
        for (int i = 0; i < mesh.size(); i++) {
            Corner corner = mesh.get(i);
            Vector3f at = pose.transformPosition(corner.at, new Vector3f());
            for (int n = i % 3 == 2 ? 2 : 1; n > 0; n--) { // a quad with two corners in one place
                state.vertex(layer, at, corner.u, corner.v, color, LIGHT);
            }
        }
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleEngine.litGroup();
    }
}
