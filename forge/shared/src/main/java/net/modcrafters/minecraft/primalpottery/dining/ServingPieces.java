package net.modcrafters.minecraft.primalpottery.dining;

import java.util.Arrays;

final class ServingPieces {
    static final ServingPieces EMPTY = new ServingPieces();
    final DiningMesh[] meshes = new DiningMesh[4];
    final Point[] centers = new Point[4];
    final Point[] edges = new Point[4];
    boolean available;

    private ServingPieces() {
        Arrays.fill(centers, Point.ZERO);
        Arrays.fill(edges, Point.ZERO);
    }

    ServingPieces(int[] pixels, Point towardDiner, double handSide) {
        this();
        if (pixels == null) return;
        boolean acrossX = Math.abs(towardDiner.z) >= Math.abs(towardDiner.x);
        boolean reverse = handSide * (acrossX ? towardDiner.z : -towardDiner.x) > 0;
        int[] counts = new int[16];
        int total = 0;
        for (int i = 0; i < pixels.length; i++) {
            if ((pixels[i] >>> 24) < 32) continue;
            int axis = acrossX ? 15 - i % 16 : i / 16;
            counts[reverse ? 15 - axis : axis]++;
            total++;
        }
        if (total == 0) return;
        double[] cuts = cutPositions(counts, total);
        for (int bite = 0; bite < 4; bite++) {
            meshes[bite] = new DiningMesh();
            double lo = reverse ? 16 - cuts[bite + 1] : cuts[bite];
            double hi = reverse ? 16 - cuts[bite] : cuts[bite + 1];
            Point sum = Point.ZERO;
            double area = 0;
            for (int i = 0; i < pixels.length; i++) {
                if ((pixels[i] >>> 24) < 32) continue;
                // FIXED displays a generated item from its back, mirrored across X.
                int x = 15 - i % 16, z = i / 16;
                int axis = acrossX ? x : z;
                double start = Math.max(lo, axis), end = Math.min(hi, axis + 1);
                if (end <= start) continue;
                double x0 = unit(acrossX ? start : x), x1 = unit(acrossX ? end : x + 1);
                double z0 = unit(acrossX ? z : start), z1 = unit(acrossX ? z + 1 : end);
                meshes[bite].pixel(x0, z0, x1, z1, pixels[i] & 0xffffff);
                double weight = end - start;
                sum = sum.add((x0 + x1) * 0.5 * weight, 0, (z0 + z1) * 0.5 * weight);
                area += weight;
            }
            Point center = sum.scale(1 / area);
            centers[bite] = center;
            double edge = unit(reverse ? lo : hi);
            edges[bite] = acrossX ? new Point(edge, 0, center.z) : new Point(center.x, 0, edge);
        }
        available = true;
    }

    private static double unit(double pixel) {
        return pixel / 16 - 0.5;
    }

    private static double[] cutPositions(int[] counts, int total) {
        double[] cuts = new double[4 + 1];
        cuts[4] = counts.length;
        int column = 0, before = 0;
        for (int bite = 1; bite < 4; bite++) {
            double target = (double) total * bite / 4;
            while (before + counts[column] < target) before += counts[column++];
            cuts[bite] = column + (target - before) / counts[column];
        }
        return cuts;
    }
}
