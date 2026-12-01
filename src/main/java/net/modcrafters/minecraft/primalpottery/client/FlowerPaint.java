package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

/** Maps one square of slip decoration across the throwing rings of each exterior face. */
final class FlowerPaint {
    private record Key(boolean plate, double x, double y, double z, java.util.List<net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc> discs, FacePaint paint) {}

    private static final java.util.LinkedHashMap<Key, Mesh> vessels = new java.util.LinkedHashMap<>(16, 0.75F, true);
    private static int cachedQuads;

    private FlowerPaint() {
    }

    static synchronized Mesh vessel(double x, double base, double z, Pottery pottery) {
        Key key = new Key(pottery.isPlate(), x, base, z, pottery.discs(), pottery.paint());
        Mesh mesh = vessels.get(key);
        if (mesh == null) {
            mesh = new Mesh();
            mesh.vessel(x, base, z, pottery.discs(), Mesh.Texture.FIRED_CLAY);
            mesh.fitSprite();
            apply(mesh, x, base, z, pottery);
            vessels.put(key, mesh);
            cachedQuads += mesh.quads().size();
            while (vessels.size() > 64 || cachedQuads > 32768) {
                cachedQuads -= vessels.pollFirstEntry().getValue().quads().size();
            }
        }
        return mesh;
    }

    static void apply(Mesh vessel, double x, double base, double z, Pottery pottery) {
        if (pottery.isPlate()) {
            PlatePaint.build(vessel, x, base, z, pottery, false);
            return;
        }
        Mesh overlay = overlay(vessel, x, base, z, pottery);
        if (pottery.hasFlowerPaint()) {
            vessel.add(overlay);
        } else {
            for (Mesh.Quad face : overlay.quads()) {
                paintRows(vessel, face, pottery.paint());
            }
        }
    }

    static Mesh overlay(Mesh vessel, double x, double base, double z, Pottery pottery) {
        Mesh overlay = new Mesh();
        if (pottery.isPlate()) {
            PlatePaint.build(overlay, x, base, z, pottery, true);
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
            Mesh.Quad paint = new Mesh.Quad(clay.nx, clay.ny, clay.nz, Mesh.Texture.FLOWER_PAINT);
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

    private static void paintRows(Mesh mesh, Mesh.Quad face, FacePaint pattern) {
        for (int row = Math.max(0, (int) Math.floor(face.v[3])); row < Math.min(16, Math.ceil(face.v[0])); row++) {
            double top = Math.max(row, face.v[3]);
            double bottom = Math.min(row + 1, face.v[0]);
            for (int x = 0; x < FacePaint.SIDE;) {
                int start = x++;
                int color = pattern.color(row * FacePaint.SIDE + start);
                while (x < FacePaint.SIDE && pattern.color(row * FacePaint.SIDE + x) == color) {
                    x++;
                }
                if (color == FacePaint.ERASE) {
                    continue;
                }
                Mesh.Quad strip = new Mesh.Quad(face.nx, face.ny, face.nz, Mesh.Texture.PIGMENT);
                strip.pigment = FacePaint.rgb(color);
                strip.cornerNormals = new float[12];
                for (int v = 0; v < 4; v++) {
                    float u = (v == 0 || v == 3 ? start : x) / 16F;
                    float t = (float) ((face.v[0] - (v < 2 ? bottom : top)) / (face.v[0] - face.v[3]));
                    strip.x[v] = sample(face.x, u, t);
                    strip.y[v] = sample(face.y, u, t);
                    strip.z[v] = sample(face.z, u, t);
                    for (int a = 0; a < 3; a++) {
                        float[] n = face.cornerNormals;
                        strip.cornerNormals[3 * v + a] = lerp(lerp(n[a], n[a+3], u), lerp(n[a+9], n[a+6], u), t);
                    }
                    strip.u[v] = strip.v[v] = 8;
                }
                mesh.quads().add(strip);
            }
        }
    }

    private static float sample(float[] values, float u, float t) {
        return lerp(lerp(values[0], values[1], u), lerp(values[3], values[2], u), t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
