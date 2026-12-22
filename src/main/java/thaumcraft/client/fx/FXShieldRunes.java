package thaumcraft.client.fx;

import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;

/** Port of 1.12.2 FXShieldRunes: a dome of runes over a pedestal. or around an entity. TODO(champions): the ripples around them. */
public class FXShieldRunes extends FXParticle {
    private static final List<SingleQuadParticle.Layer> FRAMES = IntStream.rangeClosed(1, 15)
            .mapToObj(i -> ParticleEngine.litAdditive(id("textures/models/hemis" + i + ".png"))).toList();
    private static final Identifier MODEL = id("models/obj/hemis.obj");
    private static final int LIGHT = 220;
    private static final float SIZE = 0.4F;

    private record Corner(Vector3f at, float u, float v) {}

    /** Three corners for each face. */
    private static List<Corner> mesh = List.of();

    private final Quaternionf rotation;
    /** What it stays around, null over a pedestal. */
    private final @Nullable Entity target;

    public FXShieldRunes(ClientLevel level, double x, double y, double z, @Nullable Entity target, int age, float yaw, float pitch) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.xd = this.yd = this.zd = 0.0;
        this.target = target;
        if (target == null) {
            this.setColor(0.65F, 0.1F, 0.5F);
        } else {
            this.follow();
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
        }
        this.lifetime = age + this.random.nextInt(age / 2);
        this.rotation = Axis.YP.rotationDegrees(180.0F - yaw).mul(Axis.XP.rotationDegrees(-pitch));
        if (mesh.isEmpty()) {
            mesh = loadMesh();
        }
    }

    private void follow() {
        this.setPos(this.target.getX(), this.target.getY(0.5), this.target.getZ());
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

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
        if (this.target != null) {
            this.follow();
        }
    }

    @Override
    void extract(FXRenderState state, Camera camera, float partialTick) {
        float fade = (this.age + partialTick) / this.lifetime;
        SingleQuadParticle.Layer layer = FRAMES.get(Math.min(14, (int) (14.0F * fade)));
        int color = color(this.red, this.green, this.blue, Math.min(1.0F, (1.0F - fade) * 3.0F));
        float size = this.target == null ? SIZE : 0.2F * this.target.getBbHeight();
        Vector3f origin = this.fromCamera(camera, partialTick);
        for (int i = 0; i < mesh.size(); i++) {
            Corner corner = mesh.get(i);
            Vector3f at = new Vector3f(corner.at).mul(size).rotate(this.rotation).add(origin);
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
