package net.modcrafters.minecraft.primalpottery.dining;

import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** Positions in block coordinates, shared by rendering and selection. */
public final class TableSetting {
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    public static boolean edge(int slot) { return slot >= 4 && slot < 8; }
    public static int dx(int slot) { return DX[slot - 4]; }
    public static int dz(int slot) { return DZ[slot - 4]; }
    public static double utensilX(int slot, boolean fork) {
        return .5 + dx(slot) * .3825 + dz(slot) * (fork ? -.205 : .217);
    }
    public static double utensilZ(int slot, boolean fork) {
        return .5 + dz(slot) * .3825 - dx(slot) * (fork ? -.205 : .217);
    }
    public static int settingAt(double x, double y, double z, PotteryLayout layout) {
        if (y < -.0001 || y > .0401) return -1;
        for (int slot = 4; slot < 8; slot++) {
            if (layout.at(slot) == null) continue;
            if (onStrip(slot, x, z, true) || onStrip(slot, x, z, false)) return slot;
        }
        return -1;
    }
    private static boolean onStrip(int slot, double x, double z, boolean fork) {
        return Math.abs(x - utensilX(slot, fork)) <= halfX(slot, fork) + 1e-6
                && Math.abs(z - utensilZ(slot, fork)) <= halfZ(slot, fork) + 1e-6;
    }
    public static double halfX(int slot, boolean fork) {
        return dx(slot) == 0 ? (fork ? .028 : .047) : .1125;
    }
    public static double halfZ(int slot, boolean fork) {
        return dz(slot) == 0 ? (fork ? .028 : .047) : .1125;
    }
    public static int serving(Pottery dish, int slot, double x, double z) {
        return dish.isPlatter() ? PlatterSegments.at(x - .5, z - .5) : slot;
    }
    public static double servingX(Pottery dish, int serving) {
        return dish.isPlatter() ? .5 + Math.cos(PlatterSegments.centerAngle(serving)) * dish.widestRadius() * .6 / 32
                : PotteryLayout.centerX(serving, dish);
    }
    public static double servingZ(Pottery dish, int serving) {
        return dish.isPlatter() ? .5 + Math.sin(PlatterSegments.centerAngle(serving)) * dish.widestRadius() * .6 / 32
                : PotteryLayout.centerZ(serving, dish);
    }
    public static double foodWidth(Pottery dish, int serving) {
        return dish.isPlatter() ? dish.widestRadius() * .46 / 32
                : dish.discs().get(0).radius() * 1.4 * PotteryLayout.scale(serving, dish) / 32;
    }
    private TableSetting() {}
}
