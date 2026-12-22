package thaumcraft.client.lib;

import org.joml.Vector3d;
import org.joml.Vector3f;

/** Port of glePolyCone, the GL tubing library of 1.12.2: a tube along a path, mitred at the bends. */
public final class PolyCone {
    private static final double DEGENERATE = 2.0E-6;

    @FunctionalInterface
    public interface Sink {
        /** @param point index of the point of the path that this vertex belongs to */
        void vertex(Vector3f at, float u, float v, int point);
    }

    /**
     * Draws quads. The first and the last point only tell the direction of the ends.
     *
     * @param origin added to every vertex
     * @param v      texture coordinate of the start, {@code slice} more for each segment
     */
    public static void draw(Vector3d[] p, double[] radii, int sides, Vector3f origin, float v, float slice, Sink sink) {
        int second = nextPoint(p, 0);
        Vector3d ahead = new Vector3d(p[second]).sub(p[second - 1]).normalize();
        Vector3d up = perpendicular(ahead.x == 0.0 && ahead.z == 0.0 ? new Vector3d(1.0) : new Vector3d(0.0, 1.0, 0.0), ahead);
        int i = 1;
        int next = nextPoint(p, i);
        Vector3d bend = bisector(p[0], p[1], p[next]);
        reflect(up, bend);
        while (next < p.length - 1) {
            int after = nextPoint(p, next);
            Vector3d nextBend = bisector(p[i], p[next], p[after]);
            Vector3d back = new Vector3d(p[i]).sub(p[next]).normalize();
            Vector3d y = perpendicular(up, back);
            if (y.lengthSquared() == 0.0) {
                y = back.x == 0.0 && back.y == 0.0 ? new Vector3d(0.0, 1.0, 0.0) : new Vector3d(back.y, -back.x, 0.0);
            }
            y.normalize();
            Vector3d x = new Vector3d(y).cross(back);
            Vector3f[] front = new Vector3f[sides];
            Vector3f[] rear = new Vector3f[sides];
            for (int j = 0; j < sides; j++) {
                double angle = Math.PI * 2 / sides * j;
                Vector3d side = new Vector3d(x).mul(Math.cos(angle)).add(new Vector3d(y).mul(Math.sin(angle)));
                front[j] = cut(p[i], bend, p[i], p[next], new Vector3d(side).mul(radii[next - 1])).add(origin);
                rear[j] = cut(p[next], nextBend, p[i], p[next], side.mul(radii[next])).add(origin);
            }
            for (int j = 0; j < sides; j++) {
                int k = (j + 1) % sides;
                float u0 = (float) j / sides;
                float u1 = (float) (j + 1) / sides;
                sink.vertex(front[j], u0, v, next - 1);
                sink.vertex(rear[j], u0, v + slice, next);
                sink.vertex(rear[k], u1, v + slice, next);
                sink.vertex(front[k], u1, v, next - 1);
            }
            if (next == p.length - 2) {
                // the cap; the one in front has no size
                for (int j = sides - 1; j > 1; j -= 2) {
                    for (int corner : new int[] {0, j, j - 1, j - 2}) {
                        sink.vertex(rear[corner], 1.0F, v, next);
                    }
                }
            }
            v += slice;
            i = next;
            next = after;
            bend = nextBend;
            reflect(up, bend);
        }
    }

    private static int nextPoint(Vector3d[] points, int i) {
        do {
            double way = points[i + 1].distance(points[i]);
            double sum = new Vector3d(points[i + 1]).add(points[i]).length();
            i++;
            if (way > sum * DEGENERATE) {
                break;
            }
        } while (i < points.length - 1);
        return i;
    }

    private static Vector3d perpendicular(Vector3d v, Vector3d normal) {
        return new Vector3d(v).sub(new Vector3d(normal).mul(v.dot(normal)));
    }

    private static void reflect(Vector3d v, Vector3d normal) {
        v.sub(new Vector3d(normal).mul(2.0 * v.dot(normal)));
    }

    /** Normal of the plane between two segments. */
    private static Vector3d bisector(Vector3d a, Vector3d b, Vector3d c) {
        Vector3d ab = new Vector3d(b).sub(a);
        Vector3d bc = new Vector3d(c).sub(b);
        double lengthAb = ab.length();
        double lengthBc = bc.length();
        if (lengthAb <= DEGENERATE * lengthBc) {
            return lengthBc == 0.0 ? new Vector3d() : bc.div(lengthBc);
        }
        ab.div(lengthAb);
        if (lengthBc <= DEGENERATE * lengthAb) {
            return ab;
        }
        bc.div(lengthBc);
        double dot = bc.dot(ab);
        if (Math.abs(dot) >= 0.999998) {
            return ab;
        }
        Vector3d sum = new Vector3d(bc).add(ab);
        return new Vector3d(sum).mul(dot).sub(sum).normalize();
    }

    /** Where the edge of the tube, aside of the way from a to b, meets the plane through a point. */
    private static Vector3f cut(Vector3d plane, Vector3d normal, Vector3d a, Vector3d b, Vector3d side) {
        Vector3d from = new Vector3d(a).add(side);
        Vector3d to = new Vector3d(b).add(side);
        double slope = new Vector3d(from).sub(to).dot(normal);
        if (slope == 0.0) {
            return new Vector3f(a);
        }
        double t = new Vector3d(plane).sub(to).dot(normal) / slope;
        return new Vector3f(from.mul(t).add(to.mul(1.0 - t)));
    }

    private PolyCone() {}
}
