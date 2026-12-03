package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Arrays;

/** One upright 16 by 16 face, stored once and repeated around the vessel. */
public final class FacePaint {
    private final String pixels;

    public FacePaint(String pixels) {
        this.pixels = pixels;
    }

    public String pixels() { return pixels; }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof FacePaint)) return false;
        FacePaint other = (FacePaint) obj;
        return pixels.equals(other.pixels);
    }

    @Override
    public int hashCode() { return pixels.hashCode(); }

    public static final int SIDE = 16;
    public static final int CELLS = SIDE * SIDE;
    public static final int COLORS = 16;
    public static final int ERASE = -1;
    public static final FacePaint EMPTY = new FacePaint(blankPixels());
    private static final String FLOWER_INKS = "ipygtsl";
    private static final int[] FLOWER_RGB = {0xFFF1CA, 0xEAC89A, 0xF4C04D, 0xCA8338, 0x467D68, 0x62927A, 0x83A979};
    public static final int INK_COUNT = COLORS + FLOWER_RGB.length;

    private static String blankPixels() {
        char[] pixels = new char[CELLS];
        Arrays.fill(pixels, '.');
        return new String(pixels);
    }

    public static FacePaint read(String pixels) {
        if ("flower".equals(pixels)) return readLegacyFlower();
        if (pixels.length() != CELLS || !pixels.chars().allMatch(c -> c == '.' || c >= 'A' && c < 'A' + COLORS + FLOWER_RGB.length)) {
            return EMPTY;
        }
        return new FacePaint(pixels);
    }

    private static FacePaint readLegacyFlower() {
        String rows = String.join("",
                "................", ".......ii.......", "....pp.ii.pp....", "....pi.ii.ip....",
                ".....piyyip.....", "...ppiyggyiip...", "...iiiyggyiip...", ".....piyyiip....",
                "....ii.ii.ii....", "....pp.ii.pp....", ".......ts.......", "....tt.tt..ll...",
                ".....lttstll....", "......llstt.....", ".......ts.......", "................");
        StringBuilder pixels = new StringBuilder(CELLS);
        for (char c : rows.toCharArray()) {
            pixels.append(c == '.' ? '.' : (char) ('A' + COLORS + FLOWER_INKS.indexOf(c)));
        }
        return new FacePaint(pixels.toString());
    }

    public int color(int cell) {
        char c = pixels.charAt(cell);
        return c == '.' ? ERASE : c - 'A';
    }

    public FacePaint with(int cell, int color) {
        StringBuilder next = new StringBuilder(pixels);
        next.setCharAt(cell, color == ERASE ? '.' : (char) ('A' + color));
        return new FacePaint(next.toString());
    }

    public static int flowerRgb(int color) { return FLOWER_RGB[color - COLORS]; }
}
