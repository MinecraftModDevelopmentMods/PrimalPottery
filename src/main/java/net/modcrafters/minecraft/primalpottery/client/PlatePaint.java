package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.PaintColors;
import java.util.ArrayList;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile.Station;

/** Unwraps one sector along the clay surface, from the middle of the floor to the lip. */
final class PlatePaint {
    private PlatePaint() {}

    private static List<Station> surface(Pottery plate) {
        var rim = plate.discs().getFirst();
        List<Station> path = new ArrayList<>();
        if (rim.innerRadius() > 0) {
            var cavity = PotteryProfile.cavity(plate.discs());
            path.add(new Station(cavity.getFirst().y(), 0));
            path.addAll(cavity);
        } else {
            path.add(new Station(plate.height(), 0));
        }
        path.add(new Station(plate.height(), rim.radius()));
        return path;
    }

    static void build(Mesh mesh, double x, double base, double z, Pottery plate, boolean atlas) {
        List<Station> path = surface(plate);
        double[] distance = new double[path.size()];
        for (int i = 1; i < path.size(); i++) {
            Station a = path.get(i-1), b = path.get(i);
            distance[i] = distance[i-1] + Math.hypot(b.radius()-a.radius(), b.y()-a.y());
        }
        double length = distance[distance.length-1];
        int columns = plate.paintColumns();
        for (int side = 0; side < 8; side++) {
            double angle = Math.PI / 8 + side * Math.PI / 4;
            double x0 = Math.cos(angle), z0 = Math.sin(angle);
            double x1 = Math.cos(angle + Math.PI/4), z1 = Math.sin(angle + Math.PI/4);
            for (int column = 0; column < columns; column++) {
                double left = (double)column/columns, right = (double)(column+1)/columns;
                for (int i = 1; i < path.size(); i++) {
                    if (distance[i] <= distance[i-1]) continue;
                    Station a = path.get(i-1), b = path.get(i);
                    double start = distance[i-1]*FacePaint.SIDE/length, end = distance[i]*FacePaint.SIDE/length;
                    for (double from = start; from < end;) {
                        int row = Math.min((int)from, FacePaint.SIDE-1);
                        int ink = plate.paint().color(column*FacePaint.SIDE + row);
                        double to = end;
                        if (!atlas) {
                            int stop = row+1;
                            while (stop < end && plate.paint().color(column*FacePaint.SIDE + stop) == ink) stop++;
                            to = Math.min(end, stop);
                        }
                        if (atlas || ink != FacePaint.ERASE) {
                            mesh.quads().add(strip(x, base, z, a, b, x0, z0, x1, z1, angle, left, right,
                                    start, end, from, to, column, ink, atlas));
                        }
                        from = to;
                    }
                }
            }
        }
    }

    private static Mesh.Quad strip(double x, double base, double z, Station a, Station b,
                                   double x0, double z0, double x1, double z1, double angle, double left, double right,
                                   double start, double end, double from, double to, int column, int ink, boolean atlas) {
        double rise = b.y()-a.y(), run = (b.radius()-a.radius())*Math.cos(Math.PI/8);
        double normalLength = Math.hypot(rise, run);
        double mid = angle + Math.PI/8;
        float nx = (float)(-rise*Math.cos(mid)/normalLength);
        float ny = (float)(run/normalLength);
        float nz = (float)(-rise*Math.sin(mid)/normalLength);
        Mesh.Quad q = new Mesh.Quad(nx, ny, nz, Mesh.Texture.PIGMENT);
        q.cornerNormals = new float[12];
        if (!atlas) q.pigment = PaintColors.rgb(ink);
        for (int v = 0; v < 4; v++) {
            double u = v < 2 ? from : to;
            double t = (u-start)/(end-start);
            double across = v == 0 || v == 3 ? left : right;
            // The slight inward/upward inset clears the clay, including vertical inner walls.
            double radius = Math.max(0, a.radius() + t*(b.radius()-a.radius()) - 0.008);
            q.x[v] = (float)(x + radius*(x0 + across*(x1-x0)));
            q.z[v] = (float)(z + radius*(z0 + across*(z1-z0)));
            q.y[v] = (float)(base + a.y() + t*rise + 0.012);
            q.u[v] = atlas ? (float)u : 8;
            q.v[v] = atlas ? column + 0.5F : 8;
            q.cornerNormals[v*3] = q.nx;
            q.cornerNormals[v*3+1] = q.ny;
            q.cornerNormals[v*3+2] = q.nz;
        }
        return q;
    }
}
