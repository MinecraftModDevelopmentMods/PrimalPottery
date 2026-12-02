package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Locale;

public enum PotteryType {
    LUMP("Just a lump of clay"),
    LUMP_NO_BOTTOM("A pipe?"),
    LUMP_THIN("Too thin!"),
    PLATE("A plate!"),
    PLATTER("A serving platter!"),
    POT("A bowl!"),
    JAR("Pottery"),
    JUG("A jug!");

    private final String label;

    PotteryType(String label) {
        this.label = label;
    }

    public String label() {
        return this.label;
    }

    public boolean isVessel() {
        return this == POT || this == JAR || this == JUG;
    }

    public String tooltipKey() {
        PotteryType type = isServingDish() || this.isVessel() ? this : LUMP;
        return "pottery.primalpottery.type." + type.name().toLowerCase(Locale.ROOT);
    }

    public boolean isServingDish() {
        return this == PLATE || this == PLATTER;
    }

    /** Wide mouth is a bowl, narrow mouth is a jug, and every other shape is pottery. */
    public String shapeKey() {
        String shape;
        switch (this) {
            case PLATE: shape = "plate"; break;
            case PLATTER: shape = "platter"; break;
            case JUG: shape = "jug"; break;
            case POT: shape = "bowl"; break;
            default: shape = "pottery"; break;
        }
        return "pottery.primalpottery.shape." + shape;
    }
}
