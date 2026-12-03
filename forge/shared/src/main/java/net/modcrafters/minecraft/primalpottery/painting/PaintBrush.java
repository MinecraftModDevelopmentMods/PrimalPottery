package net.modcrafters.minecraft.primalpottery.painting;

import java.util.ArrayDeque;
import java.util.Deque;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** One brush history belongs to one open menu. All mutations are made on the server thread. */
public final class PaintBrush {
    public static final int UNDO = (FacePaint.COLORS + 1) * FacePaint.CELLS;
    private static final class Edit {
        final int cell, previous;
        Edit(int cell, int previous) { this.cell = cell; this.previous = previous; }
    }
    private final Deque<Edit> history = new ArrayDeque<>();
    public static int stroke(int cell, int color) { return (color + 1) * FacePaint.CELLS + cell; }
    private static int pigment(int color) {
        if (color < FacePaint.COLORS) return color;
        if (color < 18) return 0;
        return color < 20 ? 4 : 13;
    }
    public int undoCost() { return history.isEmpty() ? 0 : pigment(history.peekLast().previous) + 2; }

    public Pottery apply(Pottery pot, int action, PigmentTanks tanks, PigmentTanks.Stock stock) {
        if (action < 0 || action > UNDO || pot == null) return null;
        Edit last = history.peekLast();
        if (action == UNDO && last == null) return null;
        int cell = action == UNDO ? last.cell : action % FacePaint.CELLS;
        int color = action == UNDO ? last.previous : action / FacePaint.CELLS - 1;
        if (cell >= pot.paintColumns() * FacePaint.SIDE || color == pot.paint().color(cell)) return null;
        if (color != FacePaint.ERASE) {
            int[] cost = new int[FacePaint.COLORS];
            cost[pigment(color)] = 1;
            if (tanks.spend(cost, stock) >= 0) return null;
        }
        if (action == UNDO) history.removeLast();
        else {
            if (history.size() >= FacePaint.CELLS) history.removeFirst();
            history.addLast(new Edit(cell, pot.paint().color(cell)));
        }
        return pot.withPaint(pot.paint().with(cell, color));
    }
}
