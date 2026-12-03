package net.modcrafters.minecraft.primalpottery.dining;

/** Tip at Z=0, grip toward +Z. The fork, spoon and knife use successive bands of cutlery.png. */
final class CutleryModels {
    static final DiningMesh FORK = fork();
    static final DiningMesh SPOON = spoon();
    static final DiningMesh KNIFE = knife();

    private CutleryModels() {}

    // Heights at the left edge, center line and right edge of a transverse section.
    private static final class Section {
        final double z, left, right, leftY, centerY, rightY, thickness;
        Section(double z, double left, double right, double leftY, double centerY, double rightY, double thickness) {
            this.z = z; this.left = left; this.right = right; this.leftY = leftY;
            this.centerY = centerY; this.rightY = rightY; this.thickness = thickness;
        }
        Point[] ring() {
            double mid = (left + right) * 0.5;
            return new Point[] {
                new Point(left, leftY, z), new Point(mid, centerY, z), new Point(right, rightY, z),
                new Point(right, rightY - thickness, z), new Point(mid, centerY - thickness, z),
                new Point(left, leftY - thickness, z)
            };
        }
    }

    private static Section symmetric(double z, double radius, double edge, double middle, double thickness) {
        return new Section(z, -radius, radius, edge, middle, edge, thickness);
    }

    private static DiningMesh fork() {
        DiningMesh mesh = new DiningMesh();
        // Slightly shorter outer tines follow the curve of the shoulder.
        for (int i = 0; i < 3; i++) {
            double x = (i - 1) * 0.49;
            double tip = Math.abs(i - 1) * 0.13;
            strip(mesh, 0, i * 0.37, i * 0.37 + 0.26,
                    new Section(tip, x - 0.048, x + 0.048, 0.09, 0.11, 0.09, 0.05),
                    new Section(0.68, x - 0.105, x + 0.105, 0.11, 0.15, 0.11, 0.08),
                    new Section(1.38, x - 0.135, x + 0.135, 0.23, 0.27, 0.23, 0.11));
        }
        strip(mesh, 0, 0, 1, symmetric(1.38, 0.625, 0.23, 0.27, 0.11),
                symmetric(1.67, 0.60, 0.26, 0.31, 0.13), symmetric(2.12, 0.26, 0.26, 0.32, 0.14),
                symmetric(2.4, 0.13, 0.21, 0.26, 0.12), collar());
        grip(mesh, 0);
        return mesh;
    }

    private static DiningMesh spoon() {
        DiningMesh mesh = new DiningMesh();
        // Raised lip and sunken center taper into the neck of the spoon.
        strip(mesh, 1, 0, 1, symmetric(0.02, 0.14, 0.35, 0.34, 0.08),
                symmetric(0.26, 0.51, 0.38, 0.23, 0.09), symmetric(0.73, 0.77, 0.40, 0.12, 0.10),
                symmetric(1.22, 0.79, 0.41, 0.12, 0.10), symmetric(1.73, 0.61, 0.38, 0.17, 0.10),
                symmetric(2.20, 0.28, 0.32, 0.24, 0.11), symmetric(2.43, 0.13, 0.24, 0.27, 0.12),
                collar());
        grip(mesh, 1);
        return mesh;
    }

    private static DiningMesh knife() {
        DiningMesh mesh = new DiningMesh();
        // The cutting edge faces the plate. A rounded nose and a deeper heel give the blade its sweep.
        strip(mesh, 2, 0, 1, new Section(0.02, 0.15, 0.25, 0.15, 0.18, 0.18, 0.06),
                new Section(0.32, -0.07, 0.35, 0.12, 0.25, 0.23, 0.07),
                new Section(0.95, -0.39, 0.36, 0.10, 0.28, 0.26, 0.08),
                new Section(2.75, -0.56, 0.32, 0.09, 0.29, 0.25, 0.08),
                new Section(3.30, -0.53, 0.29, 0.10, 0.28, 0.24, 0.08),
                new Section(3.47, -0.18, 0.25, 0.18, 0.26, 0.23, 0.12), collar());
        grip(mesh, 2);
        return mesh;
    }

    private static Section collar() {
        return symmetric(3.68, 0.19, 0.22, 0.29, 0.13);
    }

    private static void grip(DiningMesh mesh, int band) {
        strip(mesh, band, 0, 1, collar(), symmetric(3.85, 0.28, 0.28, 0.39, 0.18),
                symmetric(4.12, 0.27, 0.29, 0.40, 0.20), symmetric(4.65, 0.24, 0.28, 0.43, 0.19),
                symmetric(6.6, 0.32, 0.28, 0.44, 0.21), symmetric(7.09, 0.32, 0.25, 0.39, 0.21),
                symmetric(7.30, 0.20, 0.22, 0.32, 0.16));
    }

    private static void strip(DiningMesh mesh, int band, double leftU, double rightU, Section... sections) {
        // Sample pixel centers inside each eight-pixel band of the 32px atlas.
        float left = (float) ((2.5 + 10 * band + 7 * leftU) / 2);
        float right = (float) ((2.5 + 10 * band + 7 * rightU) / 2);
        float mid = (left + right) / 2;
        float[] u = {left, mid, right, right, mid, left};
        Point[] start = sections[0].ring();
        cap(mesh, start, u, false);
        for (int row = 1; row < sections.length; row++) {
            Point[] end = sections[row].ring();
            for (int i = 0; i < start.length; i++) {
                int j = (i + 1) % start.length;
                face(mesh, start[i], end[i], end[j], start[j], u[i], u[i], u[j], u[j]);
            }
            start = end;
        }
        cap(mesh, start, u, true);
    }

    private static void cap(DiningMesh mesh, Point[] ring, float[] u, boolean back) {
        for (int i = 0; i < 2; i++) {
            int a = i, b = i + 1, c = 4 - i, d = 5 - i;
            if (back) face(mesh, ring[d], ring[c], ring[b], ring[a], u[d], u[c], u[b], u[a]);
            else face(mesh, ring[a], ring[b], ring[c], ring[d], u[a], u[b], u[c], u[d]);
        }
    }

    private static void face(DiningMesh mesh, Point a, Point b, Point c, Point d, float... u) {
        DiningMesh.Face face = new DiningMesh.Face(0xffffff, a, b, c, d);
        for (int i = 0; i < 4; i++) {
            face.u[i] = u[i] / 16;
            face.v[i] = (float) ((0.5 + 31 * face.vertices[i].z / 7.30) / 32);
        }
        mesh.faces.add(face);
    }
}
