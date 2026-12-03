package net.modcrafters.minecraft.primalpottery.vessel;

import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;

/** Fluid amounts are millilitres; saved geometry is measured in 32nds of a block. */
public final class VesselRules {
    private VesselRules() {}

    public static int transfer(String from, int held, String into, int stored, int capacity) {
        if (held <= 0 || from.isEmpty() || (stored > 0 && !from.equals(into))) return 0;
        return Math.max(0, Math.min(held, capacity - stored));
    }

    public static int planterCapacity(Pottery pot) {
        return pot.size() == Pottery.Size.LARGE ? 1000 : 250;
    }

    /** Returns the action-bar translation for the first unmet planting requirement. */
    public static String soilWarning(Pottery pot, boolean closed, int liquid, boolean planted) {
        if (pot.classify().volume() < planterCapacity(pot)) return "message.primalpottery.soil.capacity";
        if (closed) return "message.primalpottery.soil.lid";
        if (liquid > 0) return "message.primalpottery.soil.liquid";
        if (planted) return "message.primalpottery.soil.occupied";
        return null;
    }

    public static double surface(Pottery pot, int amount, boolean soil) {
        List<PotteryProfile.Station> wall = PotteryProfile.cavity(pot.discs());
        int capacity = pot.classify().volume();
        if (wall.isEmpty() || capacity == 0) return 0;
        double bottom = wall.get(0).y(), top = wall.get(wall.size() - 1).y();
        double maximum = top - Math.min(soil ? .25 : .1, (top - bottom) / 2);
        return soil ? maximum : Math.min(maximum, PotteryProfile.fillHeight(wall,
                PotteryProfile.volume(wall) * Math.min(amount, capacity) / capacity));
    }
}
