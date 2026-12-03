package net.modcrafters.minecraft.primalpottery.wheel;

import java.util.ArrayList;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile.Station;

/** Timber profiles on the four edges of the wheel. The carved side follows the installed blueprint. */
public final class WheelGuides {
    public interface VertexSink {
        void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz);
    }

    private final List<float[]> vertices = new ArrayList<>();
    private int turn;

    public WheelGuides(Pottery pattern) {
        List<Station> wall = PotteryProfile.profile(pattern.discs(), false);
        if (wall.isEmpty()) return;
        double back = Math.max(30, 18 + pattern.widestRadius());
        double[] clearance = new double[wall.size()];
        for (int i = wall.size() - 1; i >= 0; i--) {
            Station point = wall.get(i);
            clearance[i] = 18 + point.radius();
            if (i + 1 < wall.size()) clearance[i] = Math.max(clearance[i], clearance[i + 1] - (wall.get(i + 1).y() - point.y()) / 2);
        }
        for (turn = 0; turn < 4; turn++) {
            double outside = back;
            double inside = 16 + wall.get(0).radius();
            double y = 31;
            // The one-unit foot sits on the worktop below the rotor.
            section(Math.min(28, back - 2), 31, back, Math.min(28, back - 2), 32, back);
            for (int i = 1; i < wall.size(); i++) {
                Station point = wall.get(i);
                y = 32 + wall.get(i - 1).y();
                double nextY = 32 + point.y();
                double nextInside = 16 + point.radius();
                double nextOutside = Math.max(clearance[i], outside - (nextY - y) / 2);
                section(inside, y, outside, nextInside, nextY, nextOutside);
                inside = nextInside;
                outside = nextOutside;
            }
            double top = 32 + wall.get(wall.size() - 1).y();
            face(inside, top, 17, outside, top, 17, outside, top, 15, inside, top, 15);
        }
    }

    private void section(double in, double y, double out, double nextIn, double nextY, double nextOut) {
        face(out, y, 17, out, y, 15, nextOut, nextY, 15, nextOut, nextY, 17);
        face(in, y, 17, out, y, 17, nextOut, nextY, 17, nextIn, nextY, 17);
        face(out, y, 15, in, y, 15, nextIn, nextY, 15, nextOut, nextY, 15);
        face(in, y, 15, in, y, 17, nextIn, nextY, 17, nextIn, nextY, 15);
    }
    private void face(double... p) {
        double ax = p[3]-p[0], ay = p[4]-p[1], az = p[5]-p[2];
        double bx = p[9]-p[0], by = p[10]-p[1], bz = p[11]-p[2];
        double nx = ay*bz-az*by, ny = az*bx-ax*bz, nz = ax*by-ay*bx;
        double length = Math.sqrt(nx*nx + ny*ny + nz*nz);
        if (length == 0) return;
        for (int i = 0; i < p.length; i += 3) {
            double x = p[i] - 16, y = p[i+1], z = p[i+2] - 16;
            double u = Math.abs(nx) > Math.abs(nz) ? p[i+2] / 2 : p[i] / 2;
            vertices.add(new float[]{(float) (.5 + rotatedX(x,z)/32), (float) (y/32), (float) (.5 + rotatedZ(x,z)/32),
                    (float) Math.min(15.99, u), (float) Math.min(15.99, Math.max(0, (y-31)/2)),
                    (float) (rotatedX(nx,nz)/length), (float) (ny/length), (float) (rotatedZ(nx,nz)/length)});
        }
    }
    private double rotatedX(double x, double z) {
        switch (turn) { case 1: return -z; case 2: return -x; case 3: return z; default: return x; }
    }
    private double rotatedZ(double x, double z) {
        switch (turn) { case 1: return x; case 2: return -z; case 3: return -x; default: return z; }
    }
    public void draw(VertexSink output) {
        for (float[] v : vertices) output.vertex(v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7]);
    }
}
