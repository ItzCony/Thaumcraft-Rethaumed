package thaumcraft.client.lib;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;

/** Port of 1.12.2 WavefrontObject: the triangles of a model by the names of its groups. */
public final class ObjModel {
    /** Each picture ends this much before the edge, as in 1.12. */
    private static final float INSET = 0.0005F;
    private static final Map<Identifier, ObjModel> MODELS = new HashMap<>();

    private final Map<String, List<Face>> parts = new LinkedHashMap<>();

    private record Face(Vector3f[] corners, float[][] uvs, Vector3f normal) {
    }

    private ObjModel() {
    }

    public static ObjModel get(Identifier file) {
        return MODELS.computeIfAbsent(file, ObjModel::load);
    }

    private static ObjModel load(Identifier file) {
        ObjModel model = new ObjModel();
        List<Vector3f> points = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<Face> faces = new ArrayList<>();
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] words = line.trim().split("\\s+");
                switch (words[0]) {
                    case "v" -> points.add(new Vector3f(Float.parseFloat(words[1]), Float.parseFloat(words[2]), Float.parseFloat(words[3])));
                    case "vt" -> uvs.add(new float[] {Float.parseFloat(words[1]), 1.0F - Float.parseFloat(words[2])});
                    case "g", "o" -> model.parts.put(words[1], faces = new ArrayList<>());
                    case "f" -> faces.add(face(words, points, uvs));
                    default -> {}
                }
            }
        } catch (IOException e) {
            Thaumcraft.LOGGER.error("Could not read {}", file, e);
        }
        return model;
    }

    private static Face face(String[] words, List<Vector3f> points, List<float[]> uvs) {
        Vector3f[] corners = new Vector3f[words.length - 1]; // three or four
        float[][] at = new float[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            String[] corner = words[i + 1].split("/");
            corners[i] = points.get(Integer.parseInt(corner[0]) - 1);
            at[i] = uvs.get(Integer.parseInt(corner[1]) - 1).clone();
        }
        for (int axis = 0; axis < 2; axis++) {
            float middle = 0.0F;
            for (float[] uv : at) {
                middle += uv[axis] / at.length;
            }
            for (float[] uv : at) {
                uv[axis] += uv[axis] > middle ? -INSET : INSET;
            }
        }
        Vector3f normal = new Vector3f(corners[1]).sub(corners[0]).cross(new Vector3f(corners[2]).sub(corners[0])).normalize();
        return new Face(corners, at, normal);
    }

    public Iterable<String> partNames() {
        return this.parts.keySet();
    }

    public void render(String part, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        for (Face face : this.parts.getOrDefault(part, List.of())) {
            for (int i = 0; i < 4; i++) { // a triangle is a quad with two corners in one place
                int corner = Math.min(i, face.corners.length - 1);
                buffer.addVertex(pose, face.corners[corner]).setColor(color).setUv(face.uvs[corner][0], face.uvs[corner][1]).setOverlay(overlay)
                        .setLight(light).setNormal(pose, face.normal.x, face.normal.y, face.normal.z);
            }
        }
    }
}
