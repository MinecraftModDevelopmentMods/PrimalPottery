package net.modcrafters.minecraft.primalpottery.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;

public final class Mesh {
    static final double FLUID_INSET = 0.05;

    public enum Texture {
        PLANKS,
        STONE,
        LOG,
        CLAY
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

    public void box(double x0, double y0, double z0, double x1, double y1, double z1, Texture texture) {
        this.face(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, Direction.UP, texture);
        this.face(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, Direction.DOWN, texture);
        this.face(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, Direction.NORTH, texture);
        this.face(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, Direction.SOUTH, texture);
        this.face(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, Direction.WEST, texture);
        this.face(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, Direction.EAST, texture);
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
            this.quads.add(spun);
        }
    }

    /** One upright profile on the middle of each table edge, standing perpendicular to that edge. */
    public void edgeBoards(double back, double base, double depth, List<PotteryDisc> discs, Texture texture) {
        Mesh board = new Mesh();
        board.board(back, base, 16 - depth / 2.0, depth, discs, texture);
        board.fitSprite();
        for (int edge = 0; edge < 4; edge++) {
            this.addSpun(board, edge * Math.PI / 2.0);
        }
    }

    public void vessel(double centerX, double base, double centerZ, List<PotteryDisc> discs, Texture texture) {
        List<PotteryDisc> rising = fromTheBottom(discs);
        this.revolve(centerX, base, centerZ, profile(rising, false), texture, true);
        this.revolve(centerX, base, centerZ, profile(rising, true), texture, false);
        double y = base;
        int count = rising.size();
        for (int index = 0; index < count; index++) {
            PotteryDisc disc = rising.get(index);
            double radius = clayRadius(disc);
            double inner = clampedInner(disc);
            if (index == 0) {
                this.floor(centerX, centerZ, y, radius, inner, texture, false);
            } else {
                PotteryDisc below = rising.get(index - 1);
                if (!slopes(below, disc, false)) {
                    this.ledge(centerX, centerZ, y, clayRadius(below), radius, texture, false);
                }
                if (!slopes(below, disc, true)) {
                    this.ledge(centerX, centerZ, y, clampedInner(below), inner, texture, true);
                }
            }
            y += Math.max(0, disc.height());
        }
        if (count > 0) {
            PotteryDisc top = rising.get(count - 1);
            this.floor(centerX, centerZ, y, clayRadius(top), clampedInner(top), texture, true);
        }
    }

    /**
     * A lid one layer above the pot, one pixel wider than the hole, with a small handle in the middle.
     */
    public void cover(double centerX, double base, double centerZ, Pottery.Cover cover, Texture texture) {
        double y = base + cover.top() + cover.layer();
        double radius = cover.hole() + Pottery.PIXEL / 2.0;
        double thickness = Pottery.PIXEL;
        this.cylinder(centerX, y, centerZ, thickness, radius, 0, texture);
        double handle = Math.min(thickness, radius / 2.0);
        this.cylinder(centerX, y + thickness, centerZ, thickness, handle, 0, texture);
    }

    private static double clayRadius(PotteryDisc disc) {
        return disc.radius() > Math.max(0, disc.innerRadius()) ? disc.radius() : 0;
    }

    private static double clampedInner(PotteryDisc disc) {
        return Math.min(Math.max(0, disc.innerRadius()), clayRadius(disc));
    }

    /** How far a radius change spreads on each side of the joint. Two block pixels. */
    private static final double SLOPE_REACH = Pottery.PIXEL * 2;
    private static final int SLOPE_STEPS = 4;

    private record Station(double y, double radius) {
    }

    private static final class Slope {
        final int lower;
        final double joint;
        final double r0;
        final double r1;
        double low;
        double high;

        Slope(int lower, double joint, double r0, double r1, double low, double high) {
            this.lower = lower;
            this.joint = joint;
            this.r0 = r0;
            this.r1 = r1;
            this.low = low;
            this.high = high;
        }
    }

    /** A radius change eases across the joint. A solid disc meeting a hollow one stays a sharp foot. */
    private static boolean slopes(PotteryDisc below, PotteryDisc above, boolean inner) {
        double start = inner ? clampedInner(below) : clayRadius(below);
        double end = inner ? clampedInner(above) : clayRadius(above);
        if (start <= 0 || end <= 0 || Math.abs(start - end) < 1.0e-4) {
            return false;
        }
        return inner || (clampedInner(below) <= 0) == (clampedInner(above) <= 0);
    }

    private static List<Station> profile(List<PotteryDisc> rising, boolean inner) {
        int count = rising.size();
        List<Station> stations = new ArrayList<>();
        if (count == 0) {
            return stations;
        }
        double[] y1 = new double[count];
        double[] radius = new double[count];
        double y = 0;
        for (int index = 0; index < count; index++) {
            y += Math.max(0, rising.get(index).height());
            y1[index] = y;
            radius[index] = inner ? clampedInner(rising.get(index)) : clayRadius(rising.get(index));
        }
        double top = y;
        List<Slope> slopes = new ArrayList<>();
        for (int index = 0; index < count - 1; index++) {
            if (!slopes(rising.get(index), rising.get(index + 1), inner)) {
                continue;
            }
            double joint = y1[index];
            double below = Math.max(Math.max(0, rising.get(index).height()) / 2.0, SLOPE_REACH);
            double above = Math.max(Math.max(0, rising.get(index + 1).height()) / 2.0, SLOPE_REACH);
            slopes.add(new Slope(index, joint, radius[index], radius[index + 1], joint - below, joint + above));
        }
        for (int index = 0; index < slopes.size() - 1; index++) {
            Slope first = slopes.get(index);
            Slope second = slopes.get(index + 1);
            double boundary = (first.joint + second.joint) / 2.0;
            first.high = Math.min(first.high, boundary);
            second.low = Math.max(second.low, boundary);
        }
        for (Slope slope : slopes) {
            slope.low = Math.max(0, Math.min(slope.low, slope.joint));
            slope.high = Math.min(top, Math.max(slope.high, slope.joint));
        }
        stations.add(new Station(0, radius[0]));
        double cursor = 0;
        double current = radius[0];
        int slopeAt = 0;
        for (int index = 0; index < count - 1; index++) {
            double boundary = y1[index];
            Slope slope = slopeAt < slopes.size() && slopes.get(slopeAt).lower == index ? slopes.get(slopeAt++) : null;
            if (slope != null && slope.high - slope.low > 1.0e-4) {
                addCurve(stations, slope.low, slope.high, slope.r0, slope.r1);
                cursor = slope.high;
                current = slope.r1;
            } else if (Math.abs(radius[index + 1] - current) > 1.0e-4) {
                if (boundary > cursor + 1.0e-4) {
                    stations.add(new Station(boundary, current));
                    cursor = boundary;
                }
                stations.add(new Station(boundary, radius[index + 1]));
                current = radius[index + 1];
            }
        }
        if (top > cursor + 1.0e-4) {
            stations.add(new Station(top, current));
        }
        return stations;
    }

    private static void addCurve(List<Station> stations, double low, double high, double r0, double r1) {
        for (int step = 0; step <= SLOPE_STEPS; step++) {
            double u = step / (double) SLOPE_STEPS;
            double eased = u * u * (3 - 2 * u);
            double yy = low + (high - low) * u;
            if (yy <= stations.get(stations.size() - 1).y + 1.0e-4) {
                continue;
            }
            stations.add(new Station(yy, r0 + (r1 - r0) * eased));
        }
    }

    private static double sample(List<Station> stations, double y) {
        Station chosen = stations.get(0);
        for (Station station : stations) {
            if (station.y > y + 1.0e-4) {
                double span = station.y - chosen.y;
                if (span < 1.0e-6) {
                    return station.radius;
                }
                double u = (y - chosen.y) / span;
                return chosen.radius + (station.radius - chosen.radius) * u;
            }
            chosen = station;
        }
        return chosen.radius;
    }

    private void revolve(double centerX, double base, double centerZ, List<Station> stations, Texture texture, boolean outward) {
        for (int index = 1; index < stations.size(); index++) {
            Station lower = stations.get(index - 1);
            Station upper = stations.get(index);
            this.shell(centerX, centerZ, base + lower.y, base + upper.y, lower.radius, upper.radius, texture, outward);
        }
    }

    public void board(double backX, double base, double z0, double depth, List<PotteryDisc> discs, Texture texture) {
        List<PotteryDisc> rising = fromTheBottom(discs);
        double reach = 0;
        double top = base;
        for (PotteryDisc disc : rising) {
            reach = Math.max(reach, Math.max(0, disc.radius()));
            top += Math.max(0, disc.height());
        }
        if (top <= base || depth <= 0) {
            return;
        }
        double heel = 2;
        double z1 = z0 + depth;
        this.face(backX, base, z1, backX, base, z0, backX, top, z0, backX, top, z1, Direction.EAST, texture);
        double y = base;
        int count = rising.size();
        for (int index = 0; index < count; index++) {
            PotteryDisc disc = rising.get(index);
            double height = Math.max(0, disc.height());
            double edge = cut(backX, heel, reach, Math.max(0, disc.radius()));
            double y1 = y + height;
            if (height > 0) {
                this.face(edge, y, z1, backX, y, z1, backX, y1, z1, edge, y1, z1, Direction.SOUTH, texture);
                this.face(backX, y, z0, edge, y, z0, edge, y1, z0, backX, y1, z0, Direction.NORTH, texture);
                this.face(edge, y, z0, edge, y, z1, edge, y1, z1, edge, y1, z0, Direction.WEST, texture);
            }
            if (index == 0) {
                this.face(edge, y, z0, backX, y, z0, backX, y, z1, edge, y, z1, Direction.DOWN, texture);
            } else {
                double belowEdge = cut(backX, heel, reach, Math.max(0, rising.get(index - 1).radius()));
                double west = Math.min(edge, belowEdge);
                double east = Math.max(edge, belowEdge);
                if (east - west > 1.0e-4) {
                    if (belowEdge < edge) {
                        this.face(west, y, z1, east, y, z1, east, y, z0, west, y, z0, Direction.UP, texture);
                    } else {
                        this.face(west, y, z0, east, y, z0, east, y, z1, west, y, z1, Direction.DOWN, texture);
                    }
                }
            }
            y = y1;
        }
        if (count > 0) {
            double edge = cut(backX, heel, reach, Math.max(0, rising.get(count - 1).radius()));
            this.face(edge, y, z1, backX, y, z1, backX, y, z0, edge, y, z0, Direction.UP, texture);
        }
    }

    private static List<PotteryDisc> fromTheBottom(List<PotteryDisc> discs) {
        List<PotteryDisc> rising = new ArrayList<>(discs);
        Collections.reverse(rising);
        return rising;
    }

    private static double cut(double backX, double heel, double reach, double radius) {
        return backX - heel - (reach - radius);
    }

    /**
     * The fluid body. Each open disc follows the clay's inner wall, inset so it stays inside.
     * Fill from the floor by slice volume. A full vessel's surface sits just below its rim.
     */
    public void cavity(double centerX, double base, double centerZ, List<PotteryDisc> discs, int amount) {
        int rim = openRim(discs);
        if (rim < 0 || amount <= 0) {
            return;
        }
        int end = rim;
        double capacity = 0;
        while (end < discs.size() && discs.get(end).innerRadius() > 0) {
            PotteryDisc disc = discs.get(end++);
            capacity += Pottery.cavityArea(disc.innerRadius()) * disc.height();
        }
        // Stored capacity is rounded to whole millilitres.
        double remaining = amount >= Math.round(capacity) ? capacity : amount;
        List<Station> wall = profile(fromTheBottom(discs), true);
        double y = base;
        for (int index = discs.size() - 1; index >= end; index--) {
            y += Math.max(0, discs.get(index).height());
        }
        for (int index = end - 1; index >= rim; index--) {
            PotteryDisc disc = discs.get(index);
            double height = disc.height();
            double radius = disc.innerRadius() - FLUID_INSET;
            double area = Pottery.cavityArea(disc.innerRadius());
            double sliceVolume = area * height;
            boolean top = index == rim || remaining <= sliceVolume;
            double drawHeight = Math.min(height, remaining / area);
            if (index == rim) {
                drawHeight = Math.min(drawHeight, height - Math.min(FLUID_INSET, height * 0.5));
            }
            if (radius > 0 && drawHeight > 0) {
                this.fluidAlong(centerX, centerZ, base, wall, y - base, y - base + drawHeight, top, Texture.CLAY);
            }
            if (top) {
                break;
            }
            remaining -= sliceVolume;
            y += height;
        }
    }

    private static int openRim(List<PotteryDisc> discs) {
        int rim = -1;
        for (int index = 0; index < discs.size(); index++) {
            PotteryDisc disc = discs.get(index);
            if (!Double.isFinite(disc.height()) || !Double.isFinite(disc.radius()) || !Double.isFinite(disc.innerRadius())
                    || disc.height() <= 0 || disc.radius() < 0 || disc.innerRadius() < 0) {
                return -1;
            }
            if (disc.radius() == 0 && disc.innerRadius() == 0) {
                continue;
            }
            if (disc.radius() - disc.innerRadius() < 0.5) {
                return -1;
            }
            if (rim < 0) {
                rim = index;
            }
        }
        if (rim < 0 || discs.get(rim).innerRadius() == 0) {
            return -1;
        }
        return rim;
    }

    private void fluidAlong(
            double centerX, double centerZ, double base, List<Station> wall, double low, double high, boolean cap, Texture texture
    ) {
        double y = low;
        double radius = sample(wall, low) - FLUID_INSET;
        for (Station station : wall) {
            if (station.y <= y + 1.0e-4 || station.y >= high - 1.0e-4) {
                continue;
            }
            double next = station.radius - FLUID_INSET;
            if (radius > 0 && next > 0) {
                this.shell(centerX, centerZ, base + y, base + station.y, radius, next, texture, true);
            }
            y = station.y;
            radius = next;
        }
        double end = sample(wall, high) - FLUID_INSET;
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
        float spanX = span(minX, maxX);
        float spanY = span(minY, maxY);
        float spanZ = span(minZ, maxZ);
        for (Quad quad : this.quads) {
            float ax = Math.abs(quad.nx);
            float ay = Math.abs(quad.ny);
            float az = Math.abs(quad.nz);
            for (int vertex = 0; vertex < 4; vertex++) {
                if (ay >= ax && ay >= az) {
                    quad.u[vertex] = unit(quad.x[vertex], minX, spanX);
                    quad.v[vertex] = unit(quad.z[vertex], minZ, spanZ);
                } else if (ax >= az) {
                    quad.u[vertex] = unit(quad.z[vertex], minZ, spanZ);
                    quad.v[vertex] = unit(quad.y[vertex], minY, spanY);
                } else {
                    quad.u[vertex] = unit(quad.x[vertex], minX, spanX);
                    quad.v[vertex] = unit(quad.y[vertex], minY, spanY);
                }
            }
        }
    }

    private static float span(float min, float max) {
        float span = max - min;
        return span < 1.0e-4F ? 1.0F : span;
    }

    private static float unit(float value, float min, float span) {
        return (value - min) / span * 16.0F;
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
            double[] normal = faceNormal(x1b, bottom, z1b, x0b, bottom, z0b, x0t, top, z0t);
            this.face(x1b, bottom, z1b, x0b, bottom, z0b, x0t, top, z0t, x1t, top, z1t, facing, normal[0], normal[1], normal[2], texture);
        } else {
            double[] normal = faceNormal(x0b, bottom, z0b, x1b, bottom, z1b, x1t, top, z1t);
            this.face(x0b, bottom, z0b, x1b, bottom, z1b, x1t, top, z1t, x0t, top, z0t, facing, normal[0], normal[1], normal[2], texture);
        }
    }

    /** Unit normal of the wound triangle. Steep slopes keep a wall-sized vertical part so they do not light up as caps. */
    private static double[] faceNormal(double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2) {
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
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0e-8) {
            return new double[] {0, 1, 0};
        }
        return new double[] {nx / len, ny / len, nz / len};
    }

    private void cap(double centerX, double centerZ, double y, double radius, Texture texture, boolean up) {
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
