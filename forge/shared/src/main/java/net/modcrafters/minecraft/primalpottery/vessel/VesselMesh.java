package net.modcrafters.minecraft.primalpottery.vessel;

import java.util.ArrayList;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;

/** Bakes a fitted lid, the fill line and the soil surface into the same local space as the pot. */
public abstract class VesselMesh<Q, S> {
    protected final List<Q> faces = new ArrayList<>();
    protected final double x, z, scale;
    protected final Pottery pot;
    private final int stride;

    protected VesselMesh(Pottery pot, int slot, int stride) {
        this.pot = pot;
        this.stride = stride;
        x = PotteryLayout.centerX(slot, pot);
        z = PotteryLayout.centerZ(slot, pot);
        scale = PotteryLayout.scale(slot, pot) / 32;
    }

    protected abstract float u(S sprite, double pixel);
    protected abstract float v(S sprite, double pixel);
    protected abstract Q makeQuad(int[] vertices, S sprite, double nx, double ny, double nz);

    protected void lid(S sprite, int color, boolean beside) {
        Pottery.Cover cover = pot.cover();
        if (cover == null) return;
        double bottom = beside ? 0 : cover.top() + cover.layer();
        cylinder(sprite, color, bottom, Pottery.PIXEL, cover.radius());
        cylinder(sprite, color, bottom + Pottery.PIXEL, Pottery.PIXEL, Math.min(Pottery.PIXEL, cover.radius() / 2));
    }

    protected double surface(S sprite, int color, int amount, boolean soil) {
        double height = VesselRules.surface(pot, amount, soil);
        if (height <= 0) return 0;
        double radius = PotteryProfile.sample(PotteryProfile.cavity(pot.discs()), height);
        cap(sprite, color, height, Math.max(0, radius - (soil ? 0 : .05)), true);
        return height * scale;
    }

    protected double radiusAt(double modelHeight) {
        return PotteryProfile.sample(PotteryProfile.cavity(pot.discs()), modelHeight / scale);
    }

    private void cylinder(S sprite, int color, double y, double h, double r) {
        cap(sprite, color, y + h, r, true);
        cap(sprite, color, y, r, false);
        for (int i = 0; i < 8; i++) {
            double[] a = point(i, y, r), b = point(i, y + h, r), c = point(i + 1, y + h, r), d = point(i + 1, y, r);
            face(sprite, color, a, b, c, d, false);
        }
    }

    private void cap(S sprite, int color, double y, double r, boolean up) {
        for (int i = 0; i < 8; i += 2) {
            double[] center = {0, y, 0}, a = point(i, y, r), b = point(i + 1, y, r), c = point(i + 2, y, r);
            if (up) face(sprite, color, center, c, b, a, true);
            else face(sprite, color, center, a, b, c, true);
        }
    }

    private static double[] point(int i, double y, double r) {
        double angle = (i + .5) * Math.PI / 4;
        return new double[]{r * Math.cos(angle), y, r * Math.sin(angle)};
    }

    private void face(S sprite, int color, double[] a, double[] b, double[] c, double[] d, boolean planar) {
        double ax = c[0] - a[0], ay = c[1] - a[1], az = c[2] - a[2];
        double bx = d[0] - b[0], by = d[1] - b[1], bz = d[2] - b[2];
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        double norm = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (norm < 1e-8) return;
        int normal = pack(nx / norm) | pack(ny / norm) << 8 | pack(nz / norm) << 16;
        int[] data = new int[stride * 4];
        double[][] corners = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            int k = i * stride;
            double[] from = corners[i];
            data[k] = Float.floatToRawIntBits((float) (x + from[0] * scale));
            data[k + 1] = Float.floatToRawIntBits((float) (from[1] * scale));
            data[k + 2] = Float.floatToRawIntBits((float) (z + from[2] * scale));
            data[k + 3] = abgr(color);
            double texU = planar ? Math.max(0, Math.min(16, 8 + from[0] / 2)) : (i >= 2 ? 16 : 0);
            double texV = planar ? Math.max(0, Math.min(16, 8 + from[2] / 2)) : (i == 0 || i == 3 ? 16 : 0);
            data[k + 4] = Float.floatToRawIntBits(u(sprite, texU));
            data[k + 5] = Float.floatToRawIntBits(v(sprite, texV));
            data[k + stride - 1] = normal;
        }
        faces.add(makeQuad(data, sprite, nx, ny, nz));
    }

    protected static int abgr(int rgb) {
        return 0xff000000 | (rgb & 255) << 16 | (rgb & 0x00ff00) | ((rgb >>> 16) & 255);
    }
    private static int pack(double value) { return ((int) Math.round(value * 127)) & 255; }

    /** Translate a native plant-model quad and resolve its tint while preserving UVs, lights and normals. */
    protected static int[] transform(int[] data, double x, double y, double z, double size, int tint) {
        data = data.clone();
        int stride = data.length / 4;
        for (int i = 0; i < data.length; i += stride) {
            data[i] = Float.floatToRawIntBits((float) (x + size * Float.intBitsToFloat(data[i])));
            data[i + 1] = Float.floatToRawIntBits((float) (y + size * Float.intBitsToFloat(data[i + 1])));
            data[i + 2] = Float.floatToRawIntBits((float) (z + size * Float.intBitsToFloat(data[i + 2])));
            if (tint != -1) data[i + 3] = abgr(tint);
        }
        return data;
    }
}
