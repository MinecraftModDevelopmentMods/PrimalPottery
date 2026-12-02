package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.List;

/** Piecewise-linear walls shared by the clay mesh, wheel guides and liquid measurements. */
public final class PotteryProfile {
    private PotteryProfile() {
    }

    public static double clayRadius(PotteryDisc disc) {
        return disc.radius() > Math.max(0, disc.innerRadius()) ? disc.radius() : 0;
    }

    public static double clampedInner(PotteryDisc disc) {
        return Math.min(Math.max(0, disc.innerRadius()), clayRadius(disc));
    }

    /** How far a radius change spreads on each side of the joint. Two block pixels. */
    private static final double SLOPE_REACH = Pottery.PIXEL * 2;
    private static final int SLOPE_STEPS = 4;

    public static final class Station {
        private final double y;
        private final double radius;

        public Station(double y, double radius) {
            this.y = y;
            this.radius = radius;
        }

        public double y() { return y; }

        public double radius() { return radius; }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof Station)) return false;
            Station other = (Station) obj;
            return Double.compare(y, other.y) == 0
                    && Double.compare(radius, other.radius) == 0;
        }

        @Override
        public int hashCode() { return java.util.Objects.hash(y, radius); }
    }

    private static final class Slope {
        final int lower;
        final double joint;
        final double r0;
        final double r1;
        double low;
        double high;

        Slope(int lower, double joint, double r0, double r1, double low, double high) {
            this.lower = lower;
            this.joint = joint;
            this.r0 = r0;
            this.r1 = r1;
            this.low = low;
            this.high = high;
        }
    }

    /** A radius change eases across the joint. A solid disc meeting a hollow one stays a sharp foot. */
    public static boolean slopes(PotteryDisc below, PotteryDisc above, boolean inner) {
        double start = inner ? clampedInner(below) : clayRadius(below);
        double end = inner ? clampedInner(above) : clayRadius(above);
        if (start <= 0 || end <= 0 || Math.abs(start - end) < 1.0e-4) {
            return false;
        }
        return inner || (clampedInner(below) <= 0) == (clampedInner(above) <= 0);
    }

    public static List<Station> profile(List<PotteryDisc> discs, boolean inner) {
        int count = discs.size();
        List<Station> stations = new ArrayList<>();
        if (count == 0) {
            return stations;
        }
        double[] y1 = new double[count];
        double[] radius = new double[count];
        double y = 0;
        for (int index = 0; index < count; index++) {
            y += Math.max(0, discs.get(count - 1 - index).height());
            y1[index] = y;
            radius[index] = inner ? clampedInner(discs.get(count - 1 - index)) : clayRadius(discs.get(count - 1 - index));
        }
        double top = y;
        List<Slope> slopes = new ArrayList<>();
        double sectionBase = 0;
        int firstSlope = 0;
        for (int index = 0; index < count - 1; index++) {
            PotteryDisc belowDisc = discs.get(count - 1 - index);
            PotteryDisc aboveDisc = discs.get(count - 2 - index);
            // A floor or a gap ends the continuous shell. Easing cannot cross that face.
            if ((clampedInner(belowDisc) > 0) != (clampedInner(aboveDisc) > 0)
                    || clayRadius(belowDisc) == 0 || clayRadius(aboveDisc) == 0) {
                for (int i = firstSlope; i < slopes.size(); i++) {
                    Slope slope = slopes.get(i);
                    slope.high = Math.min(slope.high, y1[index]);
                }
                sectionBase = y1[index];
                firstSlope = slopes.size();
                continue;
            }
            // Both surfaces use the same easing weights so a turn cannot thin the wall.
            if (!slopes(belowDisc, aboveDisc, false) && !slopes(belowDisc, aboveDisc, true)) {
                continue;
            }
            double joint = y1[index];
            double below = Math.max(Math.max(0, discs.get(count - 1 - index).height()) / 2.0, SLOPE_REACH);
            double above = Math.max(Math.max(0, discs.get(count - 2 - index).height()) / 2.0, SLOPE_REACH);
            slopes.add(new Slope(index, joint, radius[index], radius[index + 1], Math.max(sectionBase, joint - below), joint + above));
        }
        for (int index = 0; index < slopes.size() - 1; index++) {
            Slope first = slopes.get(index);
            Slope second = slopes.get(index + 1);
            double boundary = (first.joint + second.joint) / 2.0;
            first.high = Math.min(first.high, boundary);
            second.low = Math.max(second.low, boundary);
        }
        for (Slope slope : slopes) {
            slope.low = Math.max(0, Math.min(slope.low, slope.joint));
            slope.high = Math.min(top, Math.max(slope.high, slope.joint));
        }
        stations.add(new Station(0, radius[0]));
        double cursor = 0;
        double current = radius[0];
        int slopeAt = 0;
        for (int index = 0; index < count - 1; index++) {
            double boundary = y1[index];
            Slope slope = slopeAt < slopes.size() && slopes.get(slopeAt).lower == index ? slopes.get(slopeAt++) : null;
            if (slope != null && slope.high - slope.low > 1.0e-4) {
                addCurve(stations, slope.low, slope.high, slope.r0, slope.r1);
                cursor = slope.high;
                current = slope.r1;
            } else if (Math.abs(radius[index + 1] - current) > 1.0e-4) {
                if (boundary > cursor + 1.0e-4) {
                    stations.add(new Station(boundary, current));
                    cursor = boundary;
                }
                stations.add(new Station(boundary, radius[index + 1]));
                current = radius[index + 1];
            }
        }
        if (top > cursor + 1.0e-4) {
            stations.add(new Station(top, current));
        }
        return stations;
    }

    private static void addCurve(List<Station> stations, double low, double high, double r0, double r1) {
        for (int step = 0; step <= SLOPE_STEPS; step++) {
            double u = step / (double) SLOPE_STEPS;
            double eased = u * u * (3 - 2 * u);
            double yy = low + (high - low) * u;
            if (yy <= stations.get(stations.size() - 1).y + 1.0e-4) {
                continue;
            }
            stations.add(new Station(yy, r0 + (r1 - r0) * eased));
        }
    }

    public static double sample(List<Station> stations, double y) {
        Station chosen = stations.get(0);
        for (Station station : stations) {
            if (station.y > y + 1.0e-4) {
                double span = station.y - chosen.y;
                if (span < 1.0e-6) {
                    return station.radius;
                }
                double u = (y - chosen.y) / span;
                return chosen.radius + (station.radius - chosen.radius) * u;
            }
            chosen = station;
        }
        return chosen.radius;
    }

    /** The connected hollow above the first solid floor, in bottom-to-top order. */
    public static List<Station> cavity(List<PotteryDisc> discs) {
        List<Station> wall = profile(discs, true);
        int end = wall.size();
        while (end > 0 && wall.get(end - 1).radius == 0) {
            end--;
        }
        int start = end;
        while (start > 0 && wall.get(start - 1).radius > 0) {
            start--;
        }
        return wall.subList(start, end);
    }

    /** Exact volume of an octagonal frustum between two vertices of the rendered profile. */
    public static double volume(double height, double bottom, double top) {
        return Pottery.cavityArea(1) * height * (bottom * bottom + bottom * top + top * top) / 3;
    }

    public static double volume(List<Station> wall) {
        double sum = 0;
        for (int i = 1; i < wall.size(); i++) {
            Station a = wall.get(i - 1);
            Station b = wall.get(i);
            sum += volume(b.y - a.y, a.radius, b.radius);
        }
        return sum;
    }

    /** Height at which the connected hollow contains the requested geometric volume. */
    public static double fillHeight(List<Station> wall, double remaining) {
        for (int i = 1; i < wall.size(); i++) {
            Station a = wall.get(i - 1);
            Station b = wall.get(i);
            double height = b.y - a.y;
            double segment = volume(height, a.radius, b.radius);
            if (remaining < segment) {
                double low = 0;
                double high = 1;
                for (int step = 0; step < 32; step++) {
                    double fraction = (low + high) / 2;
                    double radius = a.radius + fraction * (b.radius - a.radius);
                    if (volume(height * fraction, a.radius, radius) < remaining) {
                        low = fraction;
                    } else {
                        high = fraction;
                    }
                }
                return a.y + height * (low + high) / 2;
            }
            remaining -= segment;
        }
        return wall.get(wall.size() - 1).y;
    }
}
