package net.modcrafters.minecraft.primalpottery.dining;

import java.util.ArrayList;
import java.util.List;

public final class DiningMesh {
    public final List<Face> faces = new ArrayList<>();
    public static final class Face {
        public final Point[] vertices;
        public final Point normal;
        public final float[] u = new float[4], v = new float[4];
        public final int rgb;
        public Face(int rgb, Point a, Point b, Point c, Point d) {
            vertices = new Point[]{a,b,c,d};
            normal = b.subtract(a).cross(c.subtract(a)).normalize();
            this.rgb = rgb;
        }
    }
    void pixel(double x, double z, double right, double front, int rgb) {
        double y = 1. / 16;
        Point a = new Point(x, 0, z), b = new Point(right, 0, z), c = new Point(right, 0, front), d = new Point(x, 0, front);
        Point e = a.add(0,y,0), f = b.add(0,y,0), g = c.add(0,y,0), h = d.add(0,y,0);
        faces.add(new Face(rgb, a,b,c,d));
        faces.add(new Face(rgb, h,g,f,e));
        faces.add(new Face(rgb, e,f,b,a));
        faces.add(new Face(rgb, f,g,c,b));
        faces.add(new Face(rgb, g,h,d,c));
        faces.add(new Face(rgb, h,e,a,d));
    }
}
