package net.modcrafters.minecraft.primalpottery.dining;

/** A position in the table model, measured in 32nds of a block. */
public final class Point {
    public static final Point ZERO = new Point(0, 0, 0);
    public final double x, y, z;
    public Point(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    public Point add(double x, double y, double z) { return new Point(this.x + x, this.y + y, this.z + z); }
    public Point add(Point p) { return add(p.x, p.y, p.z); }
    public Point subtract(Point p) { return add(-p.x, -p.y, -p.z); }
    public Point scale(double s) { return new Point(x * s, y * s, z * s); }
    public Point lerp(Point p, double t) { return add((p.x - x) * t, (p.y - y) * t, (p.z - z) * t); }
    public Point cross(Point p) { return new Point(y * p.z - z * p.y, z * p.x - x * p.z, x * p.y - y * p.x); }
    public Point normalize() {
        double n = Math.sqrt(x*x + y*y + z*z);
        return n > 0 ? scale(1 / n) : ZERO;
    }
}
