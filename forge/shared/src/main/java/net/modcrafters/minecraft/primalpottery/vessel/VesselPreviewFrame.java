package net.modcrafters.minecraft.primalpottery.vessel;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Fits the native item model and its detached lid into a 152 by 96 pixel preview.
 * Both Forge targets ship the same GUI transform (30 degree tilt, 1.75 scale, 4 pixels up). */
public final class VesselPreviewFrame {
    private static final double PIXELS_PER_UNIT = 16 * 1.75 / 32;
    private static final double TILT = Math.toRadians(30);
    private final double scale, originY, radius, lidRadius, separation;

    public VesselPreviewFrame(Pottery pot, double extraRadius, double extraHeight, boolean planted) {
        Pottery.Cover cover = planted ? null : pot.cover();
        radius = Math.max(pot.widestRadius(), extraRadius);
        lidRadius = cover == null ? 0 : cover.radius();
        separation = cover == null ? 0 : radius + lidRadius + Math.max(2, radius * .2);
        double width = cover == null ? 2 * radius : radius + separation + lidRadius;
        double height = Math.max(extraHeight, pot.height() + (cover == null ? 0 : cover.layer() + 2 * Pottery.PIXEL));
        double projected = Math.cos(TILT) * height + 2 * Math.max(radius, lidRadius) * Math.sin(TILT);
        scale = Math.min(144 / Math.max(1, width * PIXELS_PER_UNIT), 88 / Math.max(1, projected * PIXELS_PER_UNIT));
        double center = 4 - (height / 2 - 16) * Math.cos(TILT) * PIXELS_PER_UNIT;
        originY = 74 - center * scale;
    }

    public float scale() { return (float) scale; }
    public float y() { return (float) originY; }
    public float x(boolean beside, boolean lid) {
        double center = beside ? (separation + lidRadius - radius) / 2 : 0;
        double modelX = lid ? separation : 0;
        return (float) (88 + ((modelX - center) * PIXELS_PER_UNIT - 8) * scale);
    }
}
