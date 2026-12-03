package net.modcrafters.minecraft.primalpottery.template;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Orthographic view of the same vessel mesh the Forge item renders, with the rim and cavity visible. */
final class TemplatePreview {
    interface Canvas {
        void beginQuads();
        void vertex(float x, float y, int color);
        void endQuads();
    }

    private final List<Face> faces = new ArrayList<>();
    private final double centerY;
    private final double scale;
    private double lastYaw = Double.NaN, lastTilt;

    TemplatePreview(Pottery shape) {
        centerY = shape.height() / 64;
        scale = 91 * 32 / Math.max(1, Math.hypot(shape.height(), shape.widestRadius() * 2));
        new PaintedVessel(shape, (a, b, c, d, ink) -> faces.add(new Face(a, b, c, d)));
    }

    void draw(Canvas canvas, int cx, int cy, double yaw, double tilt) {
        if (yaw != lastYaw || tilt != lastTilt) {
            project(yaw, tilt);
            lastYaw = yaw;
            lastTilt = tilt;
        }
        canvas.beginQuads();
        for (Face face : faces) {
            for (int i = 0; i < 4; i++) canvas.vertex(cx + face.x[i], cy + face.y[i], face.color);
        }
        canvas.endQuads();
    }

    private void project(double yaw, double tilt) {
        double sy = Math.sin(Math.toRadians(yaw)), dy = Math.cos(Math.toRadians(yaw));
        double st = Math.sin(Math.toRadians(tilt)), dt = Math.cos(Math.toRadians(tilt));
        for (Face face : faces) {
            face.depth = 0;
            for (int i = 0; i < 4; i++) {
                PaintedVessel.Vertex v = face.vertices[i];
                double x = v.x - 0.5, y = v.y - centerY, z = v.z - 0.5;
                double forward = z * dy - x * sy;
                face.x[i] = (float) (scale * (x * dy + z * sy));
                face.y[i] = (float) (-scale * (y * dt - forward * st));
                face.depth += y * st + forward * dt;
            }
        }
        faces.sort(Comparator.comparingDouble(face -> face.depth));
    }

    private static final class Face {
        final PaintedVessel.Vertex[] vertices;
        final float[] x = new float[4], y = new float[4];
        final int color;
        double depth;

        Face(PaintedVessel.Vertex a, PaintedVessel.Vertex b, PaintedVessel.Vertex c, PaintedVessel.Vertex d) {
            vertices = new PaintedVessel.Vertex[]{a, b, c, d};
            double ux = b.x - a.x, uy = b.y - a.y, uz = b.z - a.z;
            double vx = d.x - a.x, vy = d.y - a.y, vz = d.z - a.z;
            double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
            double shade = 0.68 + (length == 0 ? 0 : 0.32 * (-0.4 * nx + 0.8 * ny + 0.44 * nz) / length);
            color = 0xff000000 | (int)(212 * shade) << 16 | (int)(149 * shade) << 8 | (int)(104 * shade);
        }
    }
}
