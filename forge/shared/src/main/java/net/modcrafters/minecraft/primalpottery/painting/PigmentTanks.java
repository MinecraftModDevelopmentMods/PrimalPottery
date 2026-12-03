package net.modcrafters.minecraft.primalpottery.painting;

import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

/** Each physical table owns its paint, each viewer supplies their own dye. */
public final class PigmentTanks {
    public interface Stock {
        int count(int color);
        void consume(int color, int count);
    }
    public interface Shortage {
        void missing(int color, int volume);
    }

    public static final int REFILL = 100;
    private final int[] amounts = new int[FacePaint.COLORS];
    public int get(int color) { return amounts[color]; }
    public void set(int color, int value) { amounts[color] = Math.max(0, Math.min(REFILL, value)); }

    /** Plan all refills before changing either inventory. Returns the first unavailable pigment or -1. */
    public int spend(int[] cost, Stock stock) {
        return spend(cost, stock, (color, volume) -> {});
    }

    private int spend(int[] cost, Stock stock, Shortage onShortage) {
        int firstShortage = -1;
        int[] refills = new int[amounts.length];
        for (int i = 0; i < amounts.length; i++) {
            int deficit = cost[i] - amounts[i];
            if (deficit <= 0) continue;
            refills[i] = (deficit + REFILL - 1) / REFILL;
            int available = stock.count(i);
            if (refills[i] > available) {
                if (firstShortage == -1) firstShortage = i;
                onShortage.missing(i, deficit - REFILL * available);
            }
        }
        if (firstShortage != -1) return firstShortage;
        for (int i = 0; i < amounts.length; i++) {
            if (refills[i] != 0) stock.consume(i, refills[i]);
            amounts[i] += refills[i] * REFILL - cost[i];
        }
        return -1;
    }

    public int stamp(FacePaint before, FacePaint after, Stock stock, Shortage onShortage) {
        int[] cost = new int[amounts.length];
        for (int i = 0; i < FacePaint.CELLS; i++) {
            int color = after.color(i);
            if (color != FacePaint.ERASE && color != before.color(i)) cost[color]++;
        }
        return spend(cost, stock, onShortage);
    }
}
