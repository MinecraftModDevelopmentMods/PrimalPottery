package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;

/** Maps one square of slip decoration across the throwing rings of each exterior face. */
final class PotteryPaint {
    private PotteryPaint() {
    }

    static Mesh overlay(Mesh vessel, double x, double base, double z, Pottery pottery) {
        Mesh overlay = new Mesh();
        if (pottery.isPlate()) {
            PlatePaint.build(overlay, x, base, z, pottery);
            return overlay;
        }
        var wall = PotteryProfile.profile(pottery.discs(), false);
        if (wall.isEmpty()) {
            return overlay;
        }
        double height = pottery.height();
        double middle = height * 0.48;
        double faceWidth = 2 * Math.sin(Math.PI / 8) * PotteryProfile.sample(wall, middle);
        double span = Math.min(faceWidth, height * 0.84);
        double bottom = base + middle - span / 2;
        double top = bottom + span;
        int clayQuads = vessel.quads().size();
        for (int i = 0; i < clayQuads; i++) {
            Mesh.Quad clay = vessel.quads().get(i);
            double low = Math.max(bottom, clay.y[0]);
            double high = Math.min(top, clay.y[3]);
            if (low >= high || clay.cornerNormals == null || clay.nx * (clay.x[0] - x) + clay.nz * (clay.z[0] - z) <= 0) {
                continue;
            }
            Mesh.Quad paint = new Mesh.Quad(clay.nx, clay.ny, clay.nz, Mesh.Texture.PIGMENT);
            paint.cornerNormals = new float[12];
            for (int v = 0; v < 4; v++) {
                int foot = v == 0 || v == 3 ? 0 : 1;
                int lip = 3 - foot;
                double y = v < 2 ? low : high;
                float t = (float) ((y - clay.y[foot]) / (clay.y[lip] - clay.y[foot]));
                // Lift the ink just clear of the clay, equally at shared facet edges.
                paint.x[v] = (float) (x + (lerp(clay.x[foot], clay.x[lip], t) - x) * 1.003);
                paint.z[v] = (float) (z + (lerp(clay.z[foot], clay.z[lip], t) - z) * 1.003);
                paint.y[v] = (float) y;
                paint.u[v] = foot == 0 ? 0 : 16;
                paint.v[v] = (float) (16 * (top - y) / span);
                for (int axis = 0; axis < 3; axis++) {
                    paint.cornerNormals[3 * v + axis] = lerp(clay.cornerNormals[3 * foot + axis], clay.cornerNormals[3 * lip + axis], t);
                }
            }
            overlay.quads().add(paint);
        }
        return overlay;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
