package net.modcrafters.minecraft.primalpottery.pottery;

/** Six equal wedges, numbered clockwise from the serving nearest the north edge. */
public final class PlatterSegments {
    public static final int COUNT = 6;
    private static final double STEP = 2 * Math.PI / COUNT;
    private static final double START = -Math.PI / 2 - STEP / 2;

    private PlatterSegments() {}

    public static double boundaryAngle(int segment) {
        return START + segment * STEP;
    }

    public static double centerAngle(int segment) {
        return boundaryAngle(segment) + STEP / 2;
    }

    public static int at(double x, double z) {
        if (x == 0 && z == 0) return 0;
        return Math.floorMod((int) Math.floor((Math.atan2(z, x) - START) / STEP), COUNT);
    }
}
