package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.Faces;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.PaintTile;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.Vertex;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile.Station;

/** Maps a four-column motif onto each octagonal sector, following the clay from floor to rim. */
final class PaintedPlate {
    private static final int COLUMNS = 4;
    private static final double ARC = Math.PI / 4;

    private PaintedPlate() {}

    static void draw(Pottery plate, Faces faces, PaintTile tile) {
        List<Station> path = surface(plate);
        double[] distance = new double[path.size()];
        for (int i = 1; i < path.size(); i++) {
            Station a = path.get(i - 1), b = path.get(i);
            distance[i] = distance[i - 1] + Math.hypot(b.radius() - a.radius(), b.y() - a.y());
        }
        double length = distance[distance.length - 1];
        if (length == 0) return;
        for (int side = 0; side < 8; side++) {
            Sector sector = new Sector((side + 0.5) * ARC);
            for (int i = 1; i < path.size(); i++) {
                double from = distance[i - 1] * FacePaint.SIDE / length;
                double to = distance[i] * FacePaint.SIDE / length;
                if (to == from) continue;
                Strip strip = new Strip(sector, path.get(i - 1), path.get(i), from, to);
                for (int column = 0; column < COLUMNS; column++) {
                    if (tile != null) {
                        strip.draw(faces, tile, column, from, to, PaintedVessel.PAINT_TEXTURE);
                    } else {
                        strip.paintCells(faces, plate.paint(), column);
                    }
                }
            }
        }
    }

    private static List<Station> surface(Pottery plate) {
        PotteryDisc rim = plate.discs().get(0);
        List<Station> path = new ArrayList<>();
        if (rim.innerRadius() > 0) {
            List<Station> cavity = PotteryProfile.cavity(plate.discs());
            path.add(new Station(cavity.get(0).y(), 0));
            path.addAll(cavity);
        } else {
            path.add(new Station(plate.height(), 0));
        }
        path.add(new Station(plate.height(), rim.radius()));
        return path;
    }

    private static final class Sector {
        final double x, z, dx, dz;

        Sector(double angle) {
            x = Math.cos(angle);
            z = Math.sin(angle);
            dx = Math.cos(angle + ARC) - x;
            dz = Math.sin(angle + ARC) - z;
        }
    }

    private static final class Strip {
        final Sector side;
        final Station low, high;
        final double from, to;

        Strip(Sector side, Station low, Station high, double from, double to) {
            this.side = side;
            this.low = low;
            this.high = high;
            this.from = from;
            this.to = to;
        }

        void paintCells(Faces faces, FacePaint paint, int column) {
            int end = Math.min(FacePaint.SIDE, (int) Math.ceil(to));
            for (int row = (int) from; row < end; row++) {
                int color = paint.color(column * FacePaint.SIDE + row);
                if (color != FacePaint.ERASE) draw(faces, null, column, Math.max(from, row), Math.min(to, row + 1), color);
            }
        }

        void draw(Faces faces, PaintTile tile, int column, double start, double end, int ink) {
            double left = column / (double) COLUMNS, right = (column + 1) / (double) COLUMNS;
            double v = tile == null ? 8 : tile.v(column + 0.5);
            faces.quad(vertex(tile, start, left, v), vertex(tile, start, right, v),
                    vertex(tile, end, right, v), vertex(tile, end, left, v), ink);
        }

        Vertex vertex(PaintTile tile, double distance, double across, double v) {
            double t = (distance - from) / (to - from);
            // The inward and upward offsets clear both vertical cavity walls and the flat plate floor.
            double radius = Math.max(0, low.radius() + t * (high.radius() - low.radius()) - 0.008) / 32;
            double y = (low.y() + t * (high.y() - low.y()) + 0.012) / 32;
            return new Vertex(0.5 + radius * (side.x + across * side.dx), y,
                    0.5 + radius * (side.z + across * side.dz), tile == null ? 8 : tile.u(distance), v);
        }
    }
}
