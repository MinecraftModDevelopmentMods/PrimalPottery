package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.List;

/** Starting clay and server-side shape validation for reusable blueprints. */
public final class PotteryTemplates {
    private PotteryTemplates() {}

    public static Pottery fresh(Pottery.Size size) {
        // Sample the starter jug into one editable ring per unit of clay.
        List<PotteryDisc> jug = Pottery.jug().discs();
        double height = jug.stream().mapToDouble(PotteryDisc::height).sum();
        double widest = jug.stream().mapToDouble(PotteryDisc::radius).max().getAsDouble();
        double scale = size.radius() / widest;
        List<PotteryDisc> rings = new ArrayList<>(size.units);
        int index = 0;
        double end = jug.get(0).height();
        for (int row = 0; row < size.units; row++) {
            double y = (row + 0.5) * height / size.units;
            while (y >= end && index + 1 < jug.size()) {
                end += jug.get(++index).height();
            }
            PotteryDisc disc = jug.get(index);
            rings.add(new PotteryDisc(1, disc.radius() * scale, disc.innerRadius() * scale));
        }
        Pottery.sealTemplate(rings);
        return new Pottery(size, rings);
    }

    /** Returns null for a drawing that cannot fit the held template. */
    public static Pottery stamp(Pottery.Size size, List<PotteryDisc> discs) {
        if (!Pottery.validProfile(size, discs)) return null;
        List<PotteryDisc> rings = new ArrayList<>(discs);
        Pottery.sealTemplate(rings);
        return new Pottery(size, rings);
    }
}
