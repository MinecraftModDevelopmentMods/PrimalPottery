package net.modcrafters.minecraft.primalpottery.pottery;

/** Four corner vessels or four edge plates. Large pottery occupies the whole block.
 * CENTER preserves the position of single-pot saves from the first Forge preview. */
public final class PotteryLayout {
    public static final int CENTER = 8, COUNT = 9;
    private static final double[] X = {.25, .75, .75, .25, .5, 5./6, .5, 1./6, .5};
    private static final double[] Z = {.25, .25, .75, .75, 1./6, .5, 5./6, .5, .5};
    private final Pottery[] pots;

    private final int[] tints;

    public PotteryLayout() {
        pots = new Pottery[COUNT];
        tints = new int[COUNT];
        java.util.Arrays.fill(tints, -1);
    }
    private PotteryLayout(Pottery[] pots, int[] tints) { this.pots = pots; this.tints = tints; }
    public Pottery at(int slot) { return slot < 0 || slot >= COUNT ? null : pots[slot]; }
    public PotteryLayout with(int slot, Pottery pot) {
        return with(slot, pot, -1);
    }
    public int tint(int slot) { return tints[slot]; }
    public PotteryLayout with(int slot, Pottery pot, int tint) {
        int[] colors = tints.clone();
        colors[slot] = tint;
        Pottery[] changed = pots.clone();
        changed[slot] = pot;
        return new PotteryLayout(changed, colors);
    }

    public int first() {
        for (int i = 0; i < COUNT; i++) if (pots[i] != null) return i;
        return -1;
    }
    public int count() {
        int count = 0;
        for (Pottery pot : pots) if (pot != null) count++;
        return count;
    }
    public static double centerX(int slot, Pottery pot) { return pot.size() == Pottery.Size.LARGE ? .5 : X[slot]; }
    public static double centerZ(int slot, Pottery pot) { return pot.size() == Pottery.Size.LARGE ? .5 : Z[slot]; }
    public static double scale(int slot, Pottery pot) { return slot >= 4 && slot < CENTER && pot.isPlate() ? 2./3 : 1; }
    public static int preferred(Pottery pot, double x, double z) {
        if (pot.size() == Pottery.Size.LARGE) return 0;
        if (!pot.isPlate()) return x < .5 ? (z < .5 ? 0 : 3) : (z < .5 ? 1 : 2);
        if (Math.abs(x - .5) > Math.abs(z - .5)) return x > .5 ? 5 : 7;
        return z > .5 ? 6 : 4;
    }

    public int destination(Pottery pot, double x, double z, boolean sneak, int faceX, int faceZ) {
        int slot = preferred(pot, x, z);
        if (fits(slot, pot)) return slot;
        if (!sneak || pot.size() == Pottery.Size.LARGE) return -1;
        if (pot.isPlate()) {
            for (int step = 1; step < 4; step++) {
                int next = 4 + (slot - 4 + step) % 4;
                if (fits(next, pot)) return next;
            }
        } else {
            // Prefer the side the player clicked, then the two edge-sharing neighbors.
            int beside = preferred(pot, X[slot] + .5 * faceX, Z[slot] + .5 * faceZ);
            if (fits(beside, pot)) return beside;
            int first = Math.min((slot + 1) % 4, (slot + 3) % 4);
            int second = Math.max((slot + 1) % 4, (slot + 3) % 4);
            if (fits(first, pot)) return first;
            if (fits(second, pot)) return second;
        }
        return -1;
    }

    public boolean fits(int slot, Pottery pot) {
        if (slot < 0 || slot >= COUNT || pots[slot] != null) return false;
        if (slot == CENTER) return first() < 0;
        if (pot.size() == Pottery.Size.LARGE) return slot == 0 && first() < 0;
        if ((slot >= 4) != pot.isPlate()) return false;
        for (int i = 0; i < COUNT; i++) {
            if (pots[i] == null) continue;
            if (i == CENTER || pots[i].size() == Pottery.Size.LARGE) return false;
            if ((i < 4) != (slot < 4) && Math.abs(X[i] - X[slot]) < 5./12 - 1e-8
                    && Math.abs(Z[i] - Z[slot]) < 5./12 - 1e-8) return false;
        }
        return true;
    }

    public int hit(double x, double z) {
        if (pots[CENTER] != null) return CENTER;
        if (pots[0] != null && pots[0].size() == Pottery.Size.LARGE) return 0;
        for (int slot = 4; slot < CENTER; slot++) {
            if (pots[slot] != null && Math.abs(x - X[slot]) <= 1./6 + 1e-6 && Math.abs(z - Z[slot]) <= 1./6 + 1e-6) return slot;
        }
        int corner = x < .5 ? (z < .5 ? 0 : 3) : (z < .5 ? 1 : 2);
        return pots[corner] == null ? -1 : corner;
    }
}
