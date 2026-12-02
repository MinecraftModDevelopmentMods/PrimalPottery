package net.modcrafters.minecraft.primalpottery.pottery;

public final class PotteryDisc {
    private final double height;
    private final double radius;
    private final double innerRadius;

    public PotteryDisc(double height, double radius, double innerRadius) {
        this.height = height;
        this.radius = radius;
        this.innerRadius = innerRadius;
    }

    public PotteryDisc(double height, double radius) {
        this(height, radius, 0);
    }

    public double height() { return height; }

    public double radius() { return radius; }

    public double innerRadius() { return innerRadius; }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof PotteryDisc)) return false;
        PotteryDisc other = (PotteryDisc) obj;
        return Double.compare(height, other.height) == 0
                && Double.compare(radius, other.radius) == 0
                && Double.compare(innerRadius, other.innerRadius) == 0;
    }

    @Override
    public int hashCode() {
        int hash = 31 * Double.hashCode(height) + Double.hashCode(radius);
        return 31 * hash + Double.hashCode(innerRadius);
    }
}
