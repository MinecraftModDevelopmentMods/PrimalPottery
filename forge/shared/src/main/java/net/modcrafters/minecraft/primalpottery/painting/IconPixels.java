package net.modcrafters.minecraft.primalpottery.painting;

import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

/** Composites the front faces of a flat item model and quantizes them to the tank palette. */
public final class IconPixels {
    private IconPixels() {}

    public static boolean spriteVertex(boolean frontOrBack, boolean south, float x, float y, float z) {
        if (!frontOrBack) return z >= 7.5f/16 && z <= 8.5f/16;
        return (x == 0 || x == 1) && (y == 0 || y == 1) && z == (south ? 8.5f : 7.5f)/16;
    }
    public static void sampleFrame(int[] pixels, java.util.function.IntBinaryOperator argbAt,
            int left, int top, int width, int height, int tint) {
        for (int i = 0; i < pixels.length; i++) {
            int x = left + (2 * (i % 16) + 1) * width / 32, y = top + (2 * (i / 16) + 1) * height / 32;
            pixels[i] = composite(pixels[i], argbAt.applyAsInt(x, y), tint);
        }
    }

    static int composite(int back, int front, int tint) {
        int alpha = (front >>> 24) * (tint >>> 24) / 255;
        if (alpha == 0) return back;
        int behind = (back >>> 24) * (255 - alpha) / 255;
        int combined = alpha + behind;
        int result = combined << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            int ink = (front >>> shift & 255) * (tint >>> shift & 255) / 255;
            result |= ((ink * alpha + (back >>> shift & 255) * behind) / combined) << shift;
        }
        return result;
    }

    public static String quantize(int[] pixels) {
        StringBuilder paint = new StringBuilder(FacePaint.CELLS);
        boolean visible = false;
        for (int argb : pixels) {
            if ((argb >>> 24) == 0) {
                paint.append('.');
                continue;
            }
            visible = true;
            int closest = 0, bestDistance = Integer.MAX_VALUE;
            for (int dye = 0; dye < FacePaint.COLORS; dye++) {
                int rgb = Pigments.ink(dye);
                int r = (argb >>> 16 & 255) - (rgb >>> 16 & 255);
                int g = (argb >>> 8 & 255) - (rgb >>> 8 & 255);
                int b = (argb & 255) - (rgb & 255);
                int distance = 3*r*r + 6*g*g + 2*b*b;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    closest = dye;
                }
            }
            paint.append((char) ('A' + closest));
        }
        return visible ? paint.toString() : "";
    }
}
