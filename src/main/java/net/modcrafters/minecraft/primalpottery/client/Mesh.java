package net.modcrafters.minecraft.primalpottery.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile.Station;

public final class Mesh {
    static final double FLUID_INSET = 0.05;
    private static final double FIRED_WALL_TILT = 0.30;

    public enum Texture {
        WHEEL_ATLAS,
        CUTLERY,
        TIMBER,
        CLAY,
        FIRED_CLAY,
        PIGMENT,
        MOSS,
        DIRT,
        GRASS,
        SAND
    }

    public static final class Quad {
        final float[] x = new float[4];
        final float[] y = new float[4];
        final float[] z = new float[4];
        final float[] u = new float[4];
        final float[] v = new float[4];
        final float nx;
        final float ny;
        final float nz;
        final Texture texture;
        int pigment = 0xFFFFFF;
        // XYZ per corner on curved walls. Flat faces use the face normal above.
        float[] cornerNormals;

        Quad(float nx, float ny, float nz, Texture texture) {
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            this.texture = texture;
        }
    }

    private final List<Quad> quads = new ArrayList<>();

    public List<Quad> quads() {
        return this.quads;
    }

    private record FiredKey(boolean plate, boolean platter, double x, double y, double z, double width, List<PotteryDisc> discs) {}
    private static final LinkedHashMap<FiredKey, Mesh> firedMeshes = new LinkedHashMap<>(16, 0.75F, true);
    private static int cachedQuads;

    static Mesh firedVessel(double x, double y, double z, Pottery pottery) {
        return firedVessel(x, y, z, pottery, 1);
    }

    static Mesh placedVessel(double x, double z, Pottery pottery, double width) {
        return firedVessel(x, 0, z, pottery, width);
    }

    /** Shared read-only clay geometry, independent of the painted design. */
    private static synchronized Mesh firedVessel(double x, double y, double z, Pottery pottery, double width) {
        FiredKey key = new FiredKey(pottery.isPlate(), pottery.isPlatter(), x, y, z, width, pottery.discs());
        Mesh mesh = firedMeshes.get(key);
        if (mesh == null) {
            mesh = new Mesh();
            mesh.vessel(x, y, z, pottery, Texture.FIRED_CLAY);
            mesh.fitSprite();
            if (width != 1) mesh.scaleWidth(x, z, width);
            firedMeshes.put(key, mesh);
            cachedQuads += mesh.quads().size();
            while (firedMeshes.size() > 64 || cachedQuads > 32768) {
                cachedQuads -= firedMeshes.pollFirstEntry().getValue().quads().size();
            }
        }
        return mesh;
    }

    private Mesh paintSurface;
    private PlacedFaces placedFaces;

    /** Only requested after shaping and scaling are complete. */
    synchronized PlacedFaces placedFaces() {
        if (placedFaces == null) placedFaces = new PlacedFaces(quads);
        return placedFaces;
    }

    /** Called on a cached fired vessel with its original placement and width. */
    synchronized Mesh paintSurface(double x, double y, double z, Pottery pottery, double width) {
        if (paintSurface == null) {
            paintSurface = PotteryPaint.overlay(this, x, y, z, pottery);
            // Plate mapping uses the profile. Wall mapping already follows the scaled mesh.
            if (pottery.isPlate() && width != 1) paintSurface.scaleWidth(x, z, width);
        }
        return paintSurface;
    }

    void vessel(double x, double base, double z, Pottery pottery, Texture texture) {
        vessel(x, base, z, pottery.discs(), texture);
        if (!pottery.isPlatter()) return;
        var rim = pottery.discs().getFirst();
        double band = Math.min(rim.radius() - rim.innerRadius(), rim.radius() * 0.23);
        Vec3 origin = new Vec3(x, base + pottery.height(), z);
        for (int i = 0; i < PlatterSegments.COUNT; i++) {
            double angle = PlatterSegments.boundaryAngle(i);
            Vec3 ray = platterRay(angle);
            Vec3 center = origin.add(ray.scale(rim.radius() - band * 0.5));
            double width = Math.min(0.38, band * 0.22);
            Vec3 across = new Vec3(-Math.sin(angle) * width, 0, Math.cos(angle) * width);
            Vec3 along = ray.scale(band * 0.34);
            Vec3 peak = center.add(0, width * 0.25, 0);
            // Six low, closed maker's marks on the lip keep the glazed eating surface continuous.
            Vec3[] edge = {center.subtract(along), center.add(across), center.add(along), center.subtract(across)};
            for (int j = 0; j < edge.length; j++) {
                rimFacet(edge[j], edge[(j + 1) % edge.length], peak, texture);
            }
        }
    }

    private static Vec3 platterRay(double angle) {
        // Convert the octagon's vertex radius into the distance to its edge along this ray.
        double facetAngle = Math.IEEEremainder(angle, Math.PI / 4);
        double scale = Math.cos(Math.PI / 8) / Math.cos(facetAngle);
        return new Vec3(scale * Math.cos(angle), 0, scale * Math.sin(angle));
    }

    private void rimFacet(Vec3 a, Vec3 b, Vec3 peak, Texture texture) {
        Vec3 normal = b.subtract(a).cross(peak.subtract(a)).normalize();
        face(a.x, a.y, a.z, b.x, b.y, b.z, peak.x, peak.y, peak.z, peak.x, peak.y, peak.z,
                Direction.UP, normal.x, normal.y, normal.z, texture);
    }

    public void box(double x0, double y0, double z0, double x1, double y1, double z1, Texture texture) {
        for (Direction direction : Direction.values()) {
            this.boxFace(x0, y0, z0, x1, y1, z1, direction, texture);
        }
    }

    void boxFace(double x0, double y0, double z0, double x1, double y1, double z1, Direction side, Texture texture) {
        switch (side) {
            case UP -> this.face(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, Direction.UP, texture);
            case DOWN -> this.face(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, Direction.DOWN, texture);
            case NORTH -> this.face(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, Direction.NORTH, texture);
            case SOUTH -> this.face(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, Direction.SOUTH, texture);
            case WEST -> this.face(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, Direction.WEST, texture);
            case EAST -> this.face(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, Direction.EAST, texture);
        }
    }

    public void boxRotated(double x0, double y0, double z0, double x1, double y1, double z1, double radians, Texture texture) {
        Mesh local = new Mesh();
        local.box(x0, y0, z0, x1, y1, z1, texture);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        for (Quad quad : local.quads) {
            Quad rotated = new Quad(quad.nx, quad.ny, quad.nz, quad.texture);
            for (int vertex = 0; vertex < 4; vertex++) {
                double dx = quad.x[vertex] - 16;
                double dz = quad.z[vertex] - 16;
                rotated.x[vertex] = (float) (16 + dx * cos - dz * sin);
                rotated.y[vertex] = quad.y[vertex];
                rotated.z[vertex] = (float) (16 + dx * sin + dz * cos);
                rotated.u[vertex] = quad.u[vertex];
                rotated.v[vertex] = quad.v[vertex];
            }
            double nx = quad.nx * cos - quad.nz * sin;
            double nz = quad.nx * sin + quad.nz * cos;
            Quad spun = new Quad((float) nx, quad.ny, (float) nz, quad.texture);
            System.arraycopy(rotated.x, 0, spun.x, 0, 4);
            System.arraycopy(rotated.y, 0, spun.y, 0, 4);
            System.arraycopy(rotated.z, 0, spun.z, 0, 4);
            System.arraycopy(rotated.u, 0, spun.u, 0, 4);
            System.arraycopy(rotated.v, 0, spun.v, 0, 4);
            this.quads.add(spun);
        }
    }

    void scaleWidth(double centerX, double centerZ, double scale) {
        for (Quad quad : quads) {
            for (int v = 0; v < 4; v++) {
                quad.x[v] = (float) (centerX + (quad.x[v] - centerX) * scale);
                quad.z[v] = (float) (centerZ + (quad.z[v] - centerZ) * scale);
            }
        }
    }

    public void add(Mesh other) {
        this.quads.addAll(other.quads);
    }

    /** Copies {@code source} spun around the wheel's centre by {@code radians}. */
    public void addSpun(Mesh source, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        for (Quad quad : source.quads) {
            double nx = quad.nx * cos - quad.nz * sin;
            double nz = quad.nx * sin + quad.nz * cos;
            Quad spun = new Quad((float) nx, quad.ny, (float) nz, quad.texture);
            for (int vertex = 0; vertex < 4; vertex++) {
                double dx = quad.x[vertex] - 16;
                double dz = quad.z[vertex] - 16;
                spun.x[vertex] = (float) (16 + dx * cos - dz * sin);
                spun.y[vertex] = quad.y[vertex];
                spun.z[vertex] = (float) (16 + dx * sin + dz * cos);
                spun.u[vertex] = quad.u[vertex];
                spun.v[vertex] = quad.v[vertex];
            }
            if (quad.cornerNormals != null) {
                spun.cornerNormals = quad.cornerNormals.clone();
                for (int i = 0; i < 12; i += 3) {
                    spun.cornerNormals[i] = (float) (quad.cornerNormals[i] * cos - quad.cornerNormals[i + 2] * sin);
                    spun.cornerNormals[i + 2] = (float) (quad.cornerNormals[i] * sin + quad.cornerNormals[i + 2] * cos);
                }
            }
            this.quads.add(spun);
        }
    }

    /** One upright profile on the middle of each table edge, standing perpendicular to that edge. */
    public void edgeBoards(double table, double base, List<PotteryDisc> discs, Texture texture) {
        List<Station> outline = PotteryProfile.profile(discs, false);
        if (outline.isEmpty()) {
            return;
        }
        double reach = discs.stream().mapToDouble(PotteryDisc::radius).max().orElse(0);
        double back = Math.max(30, 16 + reach + 2);
        Mesh board = new Mesh();
        board.box(Math.min(28, back - 2), table, 15, back, base, 17, texture);
        board.board(back, base, outline, texture);
        board.fitSprite();
        for (int edge = 0; edge < 4; edge++) {
            this.addSpun(board, edge * Math.PI / 2.0);
        }
    }

    public void vessel(double centerX, double base, double centerZ, List<PotteryDisc> discs, Texture texture) {
        List<PotteryDisc> rising = discs.reversed();
        this.revolve(centerX, base, centerZ, PotteryProfile.profile(discs, false), texture, true);
        this.revolve(centerX, base, centerZ, PotteryProfile.profile(discs, true), texture, false);
        double y = base;
        int count = rising.size();
        for (int index = 0; index < count; index++) {
            PotteryDisc disc = rising.get(index);
            double radius = PotteryProfile.clayRadius(disc);
            double inner = PotteryProfile.clampedInner(disc);
            if (index == 0) {
                this.floor(centerX, centerZ, y, radius, inner, texture, false);
            } else {
                PotteryDisc below = rising.get(index - 1);
                if (!PotteryProfile.slopes(below, disc, false)) {
                    this.ledge(centerX, centerZ, y, PotteryProfile.clayRadius(below), radius, texture, false);
                }
                if (!PotteryProfile.slopes(below, disc, true)) {
                    this.ledge(centerX, centerZ, y, PotteryProfile.clampedInner(below), inner, texture, true);
                }
            }
            y += Math.max(0, disc.height());
        }
        if (count > 0) {
            PotteryDisc top = rising.get(count - 1);
            this.floor(centerX, centerZ, y, PotteryProfile.clayRadius(top), PotteryProfile.clampedInner(top), texture, true);
        }
    }

    /**
     * A lid one layer above the pot, one pixel wider than the hole, with a small handle in the middle.
     */
    public void cover(double centerX, double base, double centerZ, Pottery.Cover cover, Texture texture) {
        double y = base + cover.top() + cover.layer();
        double radius = cover.radius();
        double thickness = Pottery.PIXEL;
        this.cylinder(centerX, y, centerZ, thickness, radius, 0, texture);
        double handle = Math.min(thickness, radius / 2.0);
        this.cylinder(centerX, y + thickness, centerZ, thickness, handle, 0, texture);
    }

    static java.util.function.DoubleUnaryOperator silhouette(List<PotteryDisc> discs, boolean inner) {
        List<Station> stations = PotteryProfile.profile(discs, inner);
        return stations.isEmpty() ? y -> 0 : y -> PotteryProfile.sample(stations, y);
    }

    private void revolve(double centerX, double base, double centerZ, List<Station> stations, Texture texture, boolean outward) {
        double[] tilts = new double[Math.max(0, stations.size() - 1)];
        for (int i = 0; i < tilts.length; i++) {
            Station a = stations.get(i);
            Station b = stations.get(i + 1);
            double height = b.y() - a.y();
            // A zero-height step or the end of a cavity breaks the smoothing across rings.
            if (height < 1.0e-4 || a.radius() <= 0 || b.radius() <= 0) {
                tilts[i] = Double.NaN;
            } else {
                double slope = Math.clamp((a.radius() - b.radius()) / height, -0.99, 0.99);
                tilts[i] = Math.atan(texture == Texture.FIRED_CLAY ? slope * FIRED_WALL_TILT : slope);
            }
        }
        for (int index = 1; index < stations.size(); index++) {
            int i = index - 1;
            if (Double.isNaN(tilts[i])) {
                continue;
            }
            Station lower = stations.get(index - 1);
            Station upper = stations.get(index);
            int first = this.quads.size();
            this.shell(centerX, centerZ, base + lower.y(), base + upper.y(), lower.radius(), upper.radius(), texture, outward);
            double bottomTilt = i > 0 && Double.isFinite(tilts[i - 1]) ? (tilts[i - 1] + tilts[i]) / 2 : tilts[i];
            double topTilt = index < tilts.length && Double.isFinite(tilts[index]) ? (tilts[i] + tilts[index]) / 2 : tilts[i];
            this.smoothWalls(first, centerX, centerZ, bottomTilt, topTilt);
        }
    }

    private void smoothWalls(int first, double centerX, double centerZ, double bottomTilt, double topTilt) {
        double bottomRadial = Math.cos(bottomTilt);
        double topRadial = Math.cos(topTilt);
        float bottomY = (float) Math.sin(bottomTilt);
        float topY = (float) Math.sin(topTilt);
        for (int i = first; i < this.quads.size(); i++) {
            Quad quad = this.quads.get(i);
            double dot = quad.nx * (quad.x[0] - centerX) + quad.nz * (quad.z[0] - centerZ);
            int sign = dot < 0 ? -1 : 1;
            quad.cornerNormals = new float[12];
            for (int v = 0; v < 4; v++) {
                double dx = quad.x[v] - centerX;
                double dz = quad.z[v] - centerZ;
                if (dx == 0 && dz == 0) {
                    dx = sign * quad.nx;
                    dz = sign * quad.nz;
                }
                double radius = Math.hypot(dx, dz);
                double scale = radius == 0 ? 0 : sign * (v < 2 ? bottomRadial : topRadial) / radius;
                quad.cornerNormals[3 * v] = (float) (dx * scale);
                quad.cornerNormals[3 * v + 1] = sign * (v < 2 ? bottomY : topY);
                quad.cornerNormals[3 * v + 2] = (float) (dz * scale);
            }
        }
    }

    /** The stationary cut follows the radius swept by the vessel's corners over a full turn. */
    private void board(double back, double base, List<Station> outline, Texture texture) {
        double bevel = Math.tan(Math.PI / 8);
        double bottom = 16 + outline.getFirst().radius();
        this.boardEnd(back, bottom, base, bevel, false, texture);
        // Keep one pixel of timber outside the widest spin. Ease the outer edge towards wide shoulders
        // from below and back towards the neck from above, keeping the board joined across sharp ledges.
        double[] clearance = new double[outline.size()];
        for (int i = outline.size() - 1; i >= 0; i--) {
            Station station = outline.get(i);
            clearance[i] = 16 + station.radius() + 2;
            if (i + 1 < outline.size()) {
                double rise = outline.get(i + 1).y() - station.y();
                clearance[i] = Math.max(clearance[i], clearance[i + 1] - rise / 2);
            }
        }
        double outer = back;
        for (int i = 1; i < outline.size(); i++) {
            Station a = outline.get(i - 1);
            Station b = outline.get(i);
            double x0 = 16 + a.radius();
            double x1 = 16 + b.radius();
            double y0 = base + a.y();
            double y1 = base + b.y();
            double nextOuter = Math.max(clearance[i], outer - (y1 - y0) / 2);
            if (y0 != y1) {
                this.face(outer, y0, 17, outer, y0, 15, nextOuter, y1, 15, nextOuter, y1, 17, Direction.EAST, texture);
                this.face(x0 + bevel, y0, 17, outer, y0, 17, nextOuter, y1, 17, x1 + bevel, y1, 17, Direction.SOUTH, texture);
                this.face(outer, y0, 15, x0 + bevel, y0, 15, x1 + bevel, y1, 15, nextOuter, y1, 15, Direction.NORTH, texture);
            }
            Direction cut = y0 != y1 ? Direction.WEST : x1 > x0 ? Direction.UP : Direction.DOWN;
            this.face(x0 + bevel, y0, 15, x0, y0, 16, x1, y1, 16, x1 + bevel, y1, 15, cut, texture);
            this.face(x0, y0, 16, x0 + bevel, y0, 17, x1 + bevel, y1, 17, x1, y1, 16, cut, texture);
            outer = nextOuter;
        }
        Station rim = outline.getLast();
        this.boardEnd(outer, 16 + rim.radius(), base + rim.y(), bevel, true, texture);
    }

    private void boardEnd(double back, double edge, double y, double bevel, boolean top, Texture texture) {
        for (int z = 15; z <= 16; z++) {
            double near = z == 15 ? edge + bevel : edge;
            double far = z == 15 ? edge : edge + bevel;
            if (top) {
                this.face(far, y, z + 1, back, y, z + 1, back, y, z, near, y, z, Direction.UP, texture);
            } else {
                this.face(near, y, z, back, y, z, back, y, z + 1, far, y, z + 1, Direction.DOWN, texture);
            }
        }
    }

    /** Fill the same hollow used for capacity, leaving the surface just below the lip. */
    public void cavity(double centerX, double base, double centerZ, Pottery pottery, int amount) {
        int capacity = pottery.classify().volume();
        if (amount <= 0 || capacity == 0) {
            return;
        }
        List<Station> wall = PotteryProfile.cavity(pottery.discs());
        double bottom = wall.getFirst().y();
        double top = wall.getLast().y();
        double volume = PotteryProfile.volume(wall) * Math.min(amount, capacity) / capacity;
        double surface = Math.min(PotteryProfile.fillHeight(wall, volume), top - Math.min(FLUID_INSET, (top - bottom) / 2));
        this.fluidAlong(centerX, centerZ, base, wall, bottom, surface, true, Texture.CLAY);
    }

    private void fluidAlong(
            double centerX, double centerZ, double base, List<Station> wall, double low, double high, boolean cap, Texture texture
    ) {
        double y = low;
        double radius = PotteryProfile.sample(wall, low) - FLUID_INSET;
        for (Station station : wall) {
            if (station.y() <= y + 1.0e-4 || station.y() >= high - 1.0e-4) {
                continue;
            }
            double next = station.radius() - FLUID_INSET;
            if (radius > 0 && next > 0) {
                this.shell(centerX, centerZ, base + y, base + station.y(), radius, next, texture, true);
            }
            y = station.y();
            radius = next;
        }
        double end = PotteryProfile.sample(wall, high) - FLUID_INSET;
        if (radius > 0 && end > 0 && high - y > 1.0e-4) {
            this.shell(centerX, centerZ, base + y, base + high, radius, end, texture, true);
        }
        if (cap && end > 0) {
            this.cap(centerX, centerZ, base + high, end, texture, true);
        }
    }

    private void shell(
            double centerX, double centerZ, double bottom, double top, double radiusBottom, double radiusTop, Texture texture, boolean outward
    ) {
        if (top - bottom < 1.0e-4 || radiusBottom <= 0 || radiusTop <= 0) {
            return;
        }
        double start = Math.PI / 8.0;
        double step = Math.PI / 4.0;
        for (int side = 0; side < 8; side++) {
            double a0 = start + side * step;
            this.band(centerX, centerZ, bottom, top, radiusBottom, radiusTop, a0, a0 + step, texture, outward);
        }
    }

    public void fitSprite() {
        if (this.quads.isEmpty()) {
            return;
        }
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (Quad quad : this.quads) {
            for (int vertex = 0; vertex < 4; vertex++) {
                minX = Math.min(minX, quad.x[vertex]);
                minY = Math.min(minY, quad.y[vertex]);
                minZ = Math.min(minZ, quad.z[vertex]);
                maxX = Math.max(maxX, quad.x[vertex]);
                maxY = Math.max(maxY, quad.y[vertex]);
                maxZ = Math.max(maxZ, quad.z[vertex]);
            }
        }
        for (Quad quad : this.quads) {
            boolean fired = quad.texture == Texture.FIRED_CLAY;
            // Ledges borrow a wall's lighting normal, but their grain still lies flat.
            boolean flat = quad.y[0] == quad.y[1] && quad.y[0] == quad.y[2] && quad.y[0] == quad.y[3];
            // Near-horizontal relief continues the lip's grain. Wall projection here can reach outside the sprite.
            boolean topProjection = flat || quad.ny > 0.9F;
            if (fired && !topProjection) {
                // Project onto the face tangent to keep diagonal and cardinal facets at the same pixel density.
                double horizontal = Math.hypot(quad.nx, quad.nz);
                double tangentX = -quad.nz / horizontal;
                double tangentZ = quad.nx / horizontal;
                double centerX = (minX + maxX) / 2;
                double centerZ = (minZ + maxZ) / 2;
                double uCenter = 8 + 4 * tangentZ; // Adjacent sides sample different patches of the slip.
                float verticalScale = Math.min(0.5F, 16F / (maxY - minY));
                for (int vertex = 0; vertex < 4; vertex++) {
                    double dx = quad.x[vertex] - centerX;
                    double dz = quad.z[vertex] - centerZ;
                    quad.u[vertex] = (float) (uCenter + (dx * tangentX + dz * tangentZ) / 2);
                    quad.v[vertex] = (maxY - quad.y[vertex]) * verticalScale;
                }
                continue;
            }
            float ax = Math.abs(quad.nx);
            float ay = Math.abs(quad.ny);
            float az = Math.abs(quad.nz);
            for (int vertex = 0; vertex < 4; vertex++) {
                if ((fired && topProjection) || (ay >= ax && ay >= az)) {
                    quad.u[vertex] = tile(quad.x[vertex] - minX);
                    quad.v[vertex] = tile(quad.z[vertex] - minZ);
                } else if (ax >= az) {
                    quad.u[vertex] = tile(quad.z[vertex] - minZ);
                    quad.v[vertex] = tile(quad.y[vertex] - minY);
                } else {
                    quad.u[vertex] = tile(quad.x[vertex] - minX);
                    quad.v[vertex] = tile(quad.y[vertex] - minY);
                }
            }
        }
    }

    /** One texture pixel per block pixel, repeating every block instead of stretching the picture. */
    private static float tile(float delta) {
        double texels = delta / 2.0;
        // On a full-block face, the far edge must reach the last side of the sprite.
        if (texels <= 16.0) {
            return (float) texels;
        }
        return (float) (texels % 16.0);
    }

    private void floor(double centerX, double centerZ, double y, double radius, double inner, Texture texture, boolean up) {
        if (radius <= 0) {
            return;
        }
        if (inner <= 0) {
            this.cap(centerX, centerZ, y, radius, texture, up);
        } else if (inner < radius) {
            this.ring(centerX, centerZ, y, radius, inner, texture, up);
        }
    }

    private void ledge(double centerX, double centerZ, double y, double lower, double upper, Texture texture, boolean hole) {
        double inner = Math.min(lower, upper);
        double outer = Math.max(lower, upper);
        if (outer <= 0 || outer - inner < 1.0e-4) {
            return;
        }
        boolean up = hole ? lower < upper : lower > upper;
        if (inner <= 0) {
            this.cap(centerX, centerZ, y, outer, texture, up);
        } else {
            // A pure up or down normal is fully lit or fully shadowed, so a radius step
            // painted a band that did not match the layer beside it. Share the wall's shade.
            this.ring(centerX, centerZ, y, outer, inner, texture, up, true, !hole);
        }
    }

    public void cylinder(double centerX, double bottom, double centerZ, double height, double radius, double inner, Texture texture) {
        int first = this.quads.size();
        double start = Math.PI / 8.0;
        double step = Math.PI / 4.0;
        for (int side = 0; side < 8; side++) {
            double a0 = start + side * step;
            double a1 = a0 + step;
            this.wall(centerX, centerZ, bottom, height, radius, a0, a1, texture, true);
            if (inner > 0) {
                this.wall(centerX, centerZ, bottom, height, inner, a0, a1, texture, false);
            }
        }
        if (texture == Texture.FIRED_CLAY) {
            this.smoothWalls(first, centerX, centerZ, 0, 0);
        }
        if (inner <= 0) {
            this.cap(centerX, centerZ, bottom + height, radius, texture, true);
            this.cap(centerX, centerZ, bottom, radius, texture, false);
        } else {
            this.ring(centerX, centerZ, bottom + height, radius, inner, texture, true);
            this.ring(centerX, centerZ, bottom, radius, inner, texture, false);
        }
    }

    private void wall(
            double centerX, double centerZ, double bottom, double height, double radius, double a0, double a1, Texture texture, boolean outward
    ) {
        this.band(centerX, centerZ, bottom, bottom + height, radius, radius, a0, a1, texture, outward);
    }

    private void band(
            double centerX, double centerZ, double bottom, double top,
            double radiusBottom, double radiusTop, double a0, double a1, Texture texture, boolean outward
    ) {
        if (top - bottom < 1.0e-4) {
            return;
        }
        double x0b = centerX + radiusBottom * Math.cos(a0);
        double z0b = centerZ + radiusBottom * Math.sin(a0);
        double x1b = centerX + radiusBottom * Math.cos(a1);
        double z1b = centerZ + radiusBottom * Math.sin(a1);
        double x0t = centerX + radiusTop * Math.cos(a0);
        double z0t = centerZ + radiusTop * Math.sin(a0);
        double x1t = centerX + radiusTop * Math.cos(a1);
        double z1t = centerZ + radiusTop * Math.sin(a1);
        Direction facing = facing(x0b, z0b, x1b, z1b, centerX, centerZ, outward);
        if (outward) {
            double[] normal = faceNormal(texture, x1b, bottom, z1b, x0b, bottom, z0b, x0t, top, z0t);
            this.face(x1b, bottom, z1b, x0b, bottom, z0b, x0t, top, z0t, x1t, top, z1t, facing, normal[0], normal[1], normal[2], texture);
        } else {
            double[] normal = faceNormal(texture, x0b, bottom, z0b, x1b, bottom, z1b, x1t, top, z1t);
            this.face(x0b, bottom, z0b, x1b, bottom, z1b, x1t, top, z1t, x0t, top, z0t, facing, normal[0], normal[1], normal[2], texture);
        }
    }

    /** Unit normal of the wound triangle. Steep slopes keep a wall-sized vertical part so they do not light up as caps. */
    private static double[] faceNormal(Texture texture, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2) {
        double ax = x1 - x0;
        double ay = y1 - y0;
        double az = z1 - z0;
        double bx = x2 - x1;
        double by = y2 - y1;
        double bz = z2 - z1;
        double nx = ay * bz - az * by;
        double ny = az * bx - ax * bz;
        double nz = ax * by - ay * bx;
        double horizontal = Math.hypot(nx, nz);
        if (horizontal > 1.0e-8 && Math.abs(ny) > horizontal * 0.99) {
            ny = Math.copySign(horizontal * 0.99, ny);
        }
        // Keep the eight directional faces legible without lighting every throwing ring like a separate bevel.
        if (texture == Texture.FIRED_CLAY) {
            ny *= FIRED_WALL_TILT;
        }
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0e-8) {
            return new double[] {0, 1, 0};
        }
        return new double[] {nx / len, ny / len, nz / len};
    }

    void cap(double centerX, double centerZ, double y, double radius, Texture texture, boolean up) {
        double start = Math.PI / 8.0;
        double step = Math.PI / 4.0;
        Direction facing = up ? Direction.UP : Direction.DOWN;
        for (int side = 0; side < 8; side += 2) {
            double a0 = start + side * step;
            double a1 = a0 + step;
            double a2 = a1 + step;
            double x0 = centerX + radius * Math.cos(a0);
            double z0 = centerZ + radius * Math.sin(a0);
            double x1 = centerX + radius * Math.cos(a1);
            double z1 = centerZ + radius * Math.sin(a1);
            double x2 = centerX + radius * Math.cos(a2);
            double z2 = centerZ + radius * Math.sin(a2);
            if (up) {
                this.face(centerX, y, centerZ, x2, y, z2, x1, y, z1, x0, y, z0, facing, texture);
            } else {
                this.face(centerX, y, centerZ, x0, y, z0, x1, y, z1, x2, y, z2, facing, texture);
            }
        }
    }

    private void ring(double centerX, double centerZ, double y, double outer, double inner, Texture texture, boolean up) {
        this.ring(centerX, centerZ, y, outer, inner, texture, up, false, true);
    }

    private void ring(
            double centerX, double centerZ, double y, double outer, double inner, Texture texture, boolean up, boolean matchWall, boolean outward
    ) {
        int first = this.quads.size();
        double start = Math.PI / 8.0;
        double step = Math.PI / 4.0;
        Direction facing = up ? Direction.UP : Direction.DOWN;
        for (int side = 0; side < 8; side++) {
            double a0 = start + side * step;
            double a1 = a0 + step;
            double ox0 = centerX + outer * Math.cos(a0);
            double oz0 = centerZ + outer * Math.sin(a0);
            double ox1 = centerX + outer * Math.cos(a1);
            double oz1 = centerZ + outer * Math.sin(a1);
            double ix0 = centerX + inner * Math.cos(a0);
            double iz0 = centerZ + inner * Math.sin(a0);
            double ix1 = centerX + inner * Math.cos(a1);
            double iz1 = centerZ + inner * Math.sin(a1);
            double nx = 0;
            double ny = up ? 1 : -1;
            double nz = 0;
            if (matchWall) {
                nx = Math.cos(a0) + Math.cos(a1);
                nz = Math.sin(a0) + Math.sin(a1);
                double len = Math.hypot(nx, nz);
                double sign = outward ? 1.0 : -1.0;
                nx = sign * nx / len;
                ny = 0;
                nz = sign * nz / len;
            }
            if (up) {
                this.face(ox0, y, oz0, ix0, y, iz0, ix1, y, iz1, ox1, y, oz1, facing, nx, ny, nz, texture);
            } else {
                this.face(ox0, y, oz0, ox1, y, oz1, ix1, y, iz1, ix0, y, iz0, facing, nx, ny, nz, texture);
            }
        }
        if (matchWall) {
            this.smoothWalls(first, centerX, centerZ, 0, 0);
        }
    }

    private static Direction facing(double x0, double z0, double x1, double z1, double centerX, double centerZ, boolean outward) {
        double mx = (x0 + x1) / 2.0 - centerX;
        double mz = (z0 + z1) / 2.0 - centerZ;
        if (!outward) {
            mx = -mx;
            mz = -mz;
        }
        if (Math.abs(mx) > Math.abs(mz)) {
            return mx > 0 ? Direction.EAST : Direction.WEST;
        }
        return mz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void face(
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            double x3, double y3, double z3,
            Direction facing,
            Texture texture
    ) {
        this.face(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, facing, facing.getStepX(), facing.getStepY(), facing.getStepZ(), texture);
    }

    private void face(
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            double x3, double y3, double z3,
            Direction facing,
            double nx,
            double ny,
            double nz,
            Texture texture
    ) {
        Quad quad = new Quad((float) nx, (float) ny, (float) nz, texture);
        put(quad, 0, x0, y0, z0, facing);
        put(quad, 1, x1, y1, z1, facing);
        put(quad, 2, x2, y2, z2, facing);
        put(quad, 3, x3, y3, z3, facing);
        this.quads.add(quad);
    }

    private static void put(Quad quad, int vertex, double x, double y, double z, Direction facing) {
        quad.x[vertex] = (float) x;
        quad.y[vertex] = (float) y;
        quad.z[vertex] = (float) z;
        float[] uv = uv(x, y, z, facing);
        quad.u[vertex] = uv[0];
        quad.v[vertex] = uv[1];
    }

    private static float[] uv(double x, double y, double z, Direction facing) {
        return switch (facing.getAxis()) {
            case X -> new float[] {(float) (z / 2.0), (float) (y / 2.0)};
            case Y -> new float[] {(float) (x / 2.0), (float) (z / 2.0)};
            case Z -> new float[] {(float) (x / 2.0), (float) (y / 2.0)};
        };
    }
}
