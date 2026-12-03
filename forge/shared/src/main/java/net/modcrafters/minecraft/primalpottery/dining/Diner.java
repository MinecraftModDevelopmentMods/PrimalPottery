package net.modcrafters.minecraft.primalpottery.dining;

/** The shared clock for four bites, including the movement of both utensils. */
public final class Diner {
    public final int player, duration;
    public final long start;
    public final boolean cutlery, fromTable, left;
    public Diner(int player, long start, int duration, boolean cutlery, boolean fromTable, boolean left) {
        this.player = player;
        this.start = start;
        this.duration = Math.max(1, duration);
        this.cutlery = cutlery;
        this.fromTable = fromTable;
        this.left = left;
    }
    public double cycle(double time) {
        return Math.max(0, Math.min(Math.nextDown(4.0), 4 * (time - start) / duration));
    }
    public long lastSwallow() { return start + (long) Math.ceil(3.79 * duration / 4); }
    public boolean beat(long time, double fraction) {
        int bite = (int) cycle(time);
        return time - start == (long) Math.ceil((bite + fraction) * duration / 4);
    }
    public double lift(double time) {
        double cycle = cycle(time);
        double phase = cycle - (int) cycle;
        if (cycle >= 3) phase = Math.min(.79, phase);
        return smooth((phase - .42) / .31) * (1 - smooth((phase - .81) / .19));
    }
    private static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }
}
