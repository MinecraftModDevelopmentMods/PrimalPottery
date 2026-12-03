package net.modcrafters.minecraft.primalpottery.pottery;

import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.Vertex;

/** Packs cached block-model vertices. Each Forge adapter supplies its atlas UVs, native stride and quad factory. */
public abstract class VesselQuadPacker<Q, S> extends BakedVessels<Q> {
    private final S clay, dyedClay;
    private final S inks;
    private final int stride;

    protected VesselQuadPacker(S clay, S inks, int stride) { this(clay, inks, clay, stride); }

    protected VesselQuadPacker(S clay, S inks, S dyedClay, int stride) {
        this.dyedClay = dyedClay;
        this.clay = clay;
        this.inks = inks;
        this.stride = stride;
    }

    /** Used by adapters that provide texture tiles for whole paint designs. */
    protected S paintSheet() { return inks; }

    protected abstract float u(S sprite, float pixels);
    protected abstract float v(S sprite, float pixels);
    protected abstract Q quad(int[] data, S sprite, float nx, float ny, float nz);

    @Override protected final Q bake(Vertex a, Vertex b, Vertex c, Vertex d, int pigment) {
        return bake(a,b,c,d,pigment,-1);
    }

    @Override protected final Q bake(Vertex a, Vertex b, Vertex c, Vertex d, int pigment, int tint) {
        // Diagonals also give floor triangles a normal when their two centre vertices coincide.
        float ax = c.x - a.x, ay = c.y - a.y, az = c.z - a.z;
        float bx = d.x - b.x, by = d.y - b.y, bz = d.z - b.z;
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        int normal = length == 0 ? 0 : pack(nx / length) | pack(ny / length) << 8 | pack(nz / length) << 16;
        S sprite = pigment == PaintedVessel.CLAY ? (tint < 0 ? clay : dyedClay) : inks;
        int color = -1;
        if (pigment == PaintedVessel.CLAY && tint >= 0) {
            color = 0xff000000 | (tint & 255) << 16 | (tint & 0xff00) | tint >>> 16;
        }
        if (pigment == PaintedVessel.PAINT_TEXTURE) sprite = paintSheet();
        int[] data = new int[stride * 4];
        write(data, 0, a, sprite, normal, pigment, color);
        write(data, stride, b, sprite, normal, pigment, color);
        write(data, stride * 2, c, sprite, normal, pigment, color);
        write(data, stride * 3, d, sprite, normal, pigment, color);
        return quad(data, sprite, nx, ny, nz);
    }

    private void write(int[] data, int index, Vertex point, S sprite, int normal, int pigment, int color) {
        // Each ink occupies one cell in the 8-column, 4-row palette. Sample its centre at every vertex.
        float x = pigment < 0 ? point.u : (pigment % 8 + .5F) * 2;
        float y = pigment < 0 ? point.v : (pigment / 8 + .5F) * 4;
        data[index] = Float.floatToRawIntBits(point.x);
        data[index + 1] = Float.floatToRawIntBits(point.y);
        data[index + 2] = Float.floatToRawIntBits(point.z);
        data[index + 3] = color;
        data[index + 4] = Float.floatToRawIntBits(u(sprite, x));
        data[index + 5] = Float.floatToRawIntBits(v(sprite, y));
        data[index + stride - 1] = normal;
    }

    private static int pack(float value) { return Math.round(value * 127) & 255; }

    @FunctionalInterface
    protected interface Diffuse {
        float shade(float x, float y, float z);
    }

    protected final void shadeWall(int[] vertices, float nx, float ny, float nz, Diffuse diffuse) {
        // Axis-based block lighting flips abruptly between neighboring rings of a curved wall.
        // Bake the directional component only. Minecraft still supplies the local sky and block light.
        float shade = wallShade(nx, ny, nz, diffuse);
        for (int i = 3; i < vertices.length; i += stride) {
            int color = vertices[i];
            int r = Math.round((color & 255) * shade);
            int g = Math.round((color >>> 8 & 255) * shade);
            int b = Math.round((color >>> 16 & 255) * shade);
            vertices[i] = (color & 0xff000000) | b << 16 | g << 8 | r;
        }
    }

    private static float wallShade(float nx, float ny, float nz, Diffuse diffuse) {
        float radial = (float) Math.hypot(nx, nz);
        if (radial == 0) return ny < 0 ? .5f : 1f;
        // Match the restrained fired-clay tilt in the modern pottery renderer.
        float slope = Math.max(-.99f, Math.min(.99f, ny / radial)) * .30f;
        float length = (float) Math.sqrt(1 + slope * slope);
        return diffuse.shade(nx / radial / length, slope / length, nz / radial / length);
    }
}
