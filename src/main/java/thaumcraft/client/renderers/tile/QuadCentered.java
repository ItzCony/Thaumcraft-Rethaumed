package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;

/** Port of 1.12.2 UtilsFX.renderQuadCentered: a picture of size 1 in the plane z = 0, seen from below z. */
final class QuadCentered {
    private static final float[][] CORNERS = {{-0.5F, 0.5F}, {0.5F, 0.5F}, {0.5F, -0.5F}, {-0.5F, -0.5F}};

    private QuadCentered() {}

    /**
     * @param frames how many pictures the texture has side by side, and which of them to draw
     * @param rest adds colour, light and what else the format needs to a vertex
     */
    static void draw(PoseStack.Pose pose, VertexConsumer buffer, int frames, int frame, Consumer<VertexConsumer> rest) {
        for (int i = 0; i < 4; i++) {
            float u = (frame + (i < 2 ? 1 : 0)) / (float) frames;
            float v = i == 0 || i == 3 ? 1.0F : 0.0F;
            rest.accept(buffer.addVertex(pose, CORNERS[i][0], CORNERS[i][1], 0.0F).setUv(u, v));
        }
    }
}
