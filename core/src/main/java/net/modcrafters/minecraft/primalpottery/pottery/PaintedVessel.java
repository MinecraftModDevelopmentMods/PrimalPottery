package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.List;

/** Bakes a stationary vessel into ordinary chunk faces. Coordinates are in local block units. */
public final class PaintedVessel {
    public static final Pottery SAMPLE = Pottery.jug().withPaint(FacePaint.read("flower"));
    public static final int CLAY = -1;
    static final int PAINT_TEXTURE = -2;
    private static final int SIDES = 8;
    private static final double UNITS = 32;
    private static final double HALF_FACET_U = Math.sin(Math.PI / SIDES) * 16 / UNITS;
    private static final double[] X = new double[SIDES + 1];
    private static final double[] Z = new double[SIDES + 1];
    static {
        for (int side = 0; side <= SIDES; side++) {
            double angle = (side % SIDES + 0.5) * Math.PI / 4;
            X[side] = Math.cos(angle) / UNITS;
            Z[side] = Math.sin(angle) / UNITS;
        }
    }

    public interface Faces {
        void quad(Vertex a, Vertex b, Vertex c, Vertex d, int pigment);
    }

    public static final class Vertex {
        public final float x, y, z, u, v;

        Vertex placed(double centerX, double centerZ, double scale) {
            return new Vertex(centerX + (x - .5) * scale, y * scale, centerZ + (z - .5) * scale, u, v);
        }

        Vertex(double x, double y, double z, double u, double v) {
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
            this.u = (float) u;
            this.v = (float) v;
        }
    }

    /** Bounds within a stitched paint sheet, in Minecraft's 0..16 sprite coordinates. */
    public static final class PaintTile {
        private final double u, v, size;

        private final boolean opaque;

        double u(double px) { return u + size * px / 16; }
        double v(double px) { return v + size * px / 16; }

        public PaintTile(double u, double v, double size, boolean opaque) {
            this.opaque = opaque;
            this.u = u;
            this.v = v;
            this.size = size;
        }
    }

    private final PaintTile tile;
    private final Pottery pot;
    private final Faces faces;
    private final double paintTop;
    private final double paintSpan;
    private final int[] nextPaintRow = new int[FacePaint.SIDE];

    public PaintedVessel(Pottery pot, Faces faces) {
        this(pot, faces, null);
    }

    public PaintedVessel(Pottery pot, Faces faces, PaintTile tile) {
        this.tile = tile;
        this.pot = pot;
        this.faces = faces;
        List<PotteryProfile.Station> outside = PotteryProfile.profile(pot.discs(), false);
        double middle = pot.height() * 0.48;
        paintSpan = Math.min(2 * Math.sin(Math.PI / 8) * PotteryProfile.sample(outside, middle), pot.height() * 0.84);
        paintTop = middle + paintSpan / 2;
        if (tile == null && !pot.isPlate()) findMatchingRows(pot.paint().pixels());
        surface(outside, true);
        surface(PotteryProfile.profile(pot.discs(), true), false);
        PotteryDisc lip = pot.discs().get(0);
        PotteryDisc foot = pot.discs().get(pot.discs().size() - 1);
        ring(pot.height(), lip.radius(), lip.innerRadius(), true);
        ring(0, foot.radius(), foot.innerRadius(), false);
        if (pot.isPlate() && !FacePaint.EMPTY.equals(pot.paint())) PaintedPlate.draw(pot, faces, tile);
    }

    private void findMatchingRows(String pixels) {
        for (int row = FacePaint.SIDE - 1; row >= 0; row--) {
            int next = row + 1;
            nextPaintRow[row] = next < FacePaint.SIDE && pixels.regionMatches(row * 16, pixels, next * 16, 16)
                    ? nextPaintRow[next] : next;
        }
    }

    private void surface(List<PotteryProfile.Station> outline, boolean outside) {
        for (int i = 1; i < outline.size(); i++) {
            PotteryProfile.Station low = outline.get(i - 1);
            PotteryProfile.Station high = outline.get(i);
            if (low.y() == high.y()) {
                ring(low.y(), Math.max(low.radius(), high.radius()), Math.min(low.radius(), high.radius()),
                        outside == (low.radius() > high.radius()));
                continue;
            }
            if (low.radius() == 0 && high.radius() == 0) continue;
            boolean covered = outside && !pot.isPlate() && tile != null && tile.opaque && paintSpan > 0
                    && low.y() >= paintTop - paintSpan && high.y() <= paintTop;
            for (int side = 0; side < SIDES; side++) {
                if (!covered) clayWall(low, high, side, outside);
                if (outside && !pot.isPlate() && !FacePaint.EMPTY.equals(pot.paint())) paint(low, high, side);
            }
        }
    }

    private void clayWall(PotteryProfile.Station low, PotteryProfile.Station high, int side, boolean outside) {
        // Carry the clay grain across profile joints. Repeating a whole sprite on each
        // thin ring creates horizontal bands even under uniform lighting.
        double center = 8 + 4 * Math.cos((side + 1) * 2 * Math.PI / SIDES);
        double bottomV = (pot.height() - low.y()) * 16 / UNITS;
        double topV = (pot.height() - high.y()) * 16 / UNITS;
        Vertex a = vertex(side, low.radius(), low.y(), center - low.radius() * HALF_FACET_U, bottomV);
        Vertex b = vertex(side + 1, low.radius(), low.y(), center + low.radius() * HALF_FACET_U, bottomV);
        Vertex c = vertex(side + 1, high.radius(), high.y(), center + high.radius() * HALF_FACET_U, topV);
        Vertex d = vertex(side, high.radius(), high.y(), center - high.radius() * HALF_FACET_U, topV);
        if (outside) faces.quad(b, a, d, c, CLAY);
        else faces.quad(a, b, c, d, CLAY);
    }

    private void ring(double y, double outer, double inner, boolean up) {
        if (outer <= inner) return;
        for (int side = 0; side < SIDES; side++) {
            Vertex a = vertex(side, outer, y, 0, 16);
            Vertex b = vertex(side + 1, outer, y, 16, 16);
            Vertex c = vertex(side + 1, inner, y, 16, 0);
            Vertex d = vertex(side, inner, y, 0, 0);
            if (up) faces.quad(d, c, b, a, CLAY);
            else faces.quad(a, b, c, d, CLAY);
        }
    }

    private Vertex vertex(int side, double radius, double y, double u, double v) {
        return new Vertex(0.5 + X[side] * radius, y / UNITS, 0.5 + Z[side] * radius, u, v);
    }

    private Vertex paintVertex(int side, double radius, double y, int column) {
        return paintVertex(side, radius, y, column, 8, 8);
    }

    private Vertex tileVertex(int side, double radius, double y, int column) {
        double u = tile.u + tile.size * column / FacePaint.SIDE;
        double v = tile.v + tile.size * (paintTop - y) / paintSpan;
        return paintVertex(side, radius, y, column, u, v);
    }

    private Vertex paintVertex(int side, double radius, double y, int column, double u, double v) {
        double t = column / (double) FacePaint.SIDE;
        double x = X[side + 1] + (X[side] - X[side + 1]) * t;
        double z = Z[side + 1] + (Z[side] - Z[side + 1]) * t;
        return new Vertex(0.5 + x * radius * 1.003, y / UNITS, 0.5 + z * radius * 1.003, u, v);
    }

    private void paint(PotteryProfile.Station low, PotteryProfile.Station high, int side) {
        if (paintSpan <= 0 || high.y() <= paintTop - paintSpan || low.y() >= paintTop) return;
        double slope = (high.radius() - low.radius()) / (high.y() - low.y());
        if (tile != null) {
            double top = Math.min(high.y(), paintTop);
            double bottom = Math.max(low.y(), paintTop - paintSpan);
            double r0 = low.radius() + (bottom - low.y()) * slope;
            double r1 = low.radius() + (top - low.y()) * slope;
            faces.quad(tileVertex(side, r0, bottom, 0), tileVertex(side, r0, bottom, 16),
                    tileVertex(side, r1, top, 16), tileVertex(side, r1, top, 0), PAINT_TEXTURE);
            return;
        }
        for (int row = 0; row < FacePaint.SIDE;) {
            int end = nextPaintRow[row];
            double top = Math.min(high.y(), paintTop - row * paintSpan / 16);
            double bottom = Math.max(low.y(), paintTop - end * paintSpan / 16);
            int offset = row * 16;
            row = end;
            if (top <= bottom) continue;
            double r0 = low.radius() + (bottom - low.y()) * slope;
            double r1 = low.radius() + (top - low.y()) * slope;
            for (int x = 0; x < FacePaint.SIDE;) {
                int start = x++;
                int ink = pot.paint().color(offset + start);
                while (x < 16 && pot.paint().color(offset + x) == ink) x++;
                if (ink != FacePaint.ERASE) faces.quad(paintVertex(side, r0, bottom, start),
                        paintVertex(side, r0, bottom, x), paintVertex(side, r1, top, x), paintVertex(side, r1, top, start), ink);
            }
        }
    }
}
