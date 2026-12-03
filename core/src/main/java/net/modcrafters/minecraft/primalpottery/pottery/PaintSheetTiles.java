package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/** One allocation table per stitched sprite. A chunk's UVs remain valid until the next atlas reload. */
public final class PaintSheetTiles {
    public static final int SIZE = 256;
    private static final int SIDE = FacePaint.SIDE;
    private static final int COLUMNS = SIZE / SIDE;
    private final Map<FacePaint, PaintedVessel.PaintTile> tiles = new HashMap<>();
    private final ArrayDeque<Upload> pending = new ArrayDeque<>();

    /** Sample the active resource pack once. Both native pixel formats keep alpha in the high byte. */
    public static int[] palette(int width, int height, IntBinaryOperator pixel) {
        int[] colors = new int[FacePaint.INK_COUNT];
        for (int ink = 0; ink < colors.length; ink++) {
            int x = (2 * (ink % 8) + 1) * width / 16;
            int y = (2 * (ink / 8) + 1) * height / 8;
            colors[ink] = pixel.applyAsInt(x, y);
        }
        return colors;
    }

    /** Chunk workers reserve tiles. The native texture ticker consumes each upload once. */
    public synchronized PaintedVessel.PaintTile reserve(FacePaint paint, int[] colors) {
        if (FacePaint.EMPTY.equals(paint)) return null;
        PaintedVessel.PaintTile cached = tiles.get(paint);
        if (cached != null) return cached;
        if (tiles.size() == COLUMNS * COLUMNS) return null;
        int x = tiles.size() % COLUMNS;
        int y = tiles.size() / COLUMNS;
        int[] pixels = new int[FacePaint.CELLS];
        boolean opaque = true;
        for (int i = 0; i < pixels.length; i++) {
            int ink = paint.color(i);
            pixels[i] = ink == FacePaint.ERASE ? 0 : colors[ink];
            opaque &= pixels[i] >>> 24 == 255;
        }
        double span = 16.0 / COLUMNS;
        PaintedVessel.PaintTile tile = new PaintedVessel.PaintTile(x * span, y * span, span, opaque);
        tiles.put(paint, tile);
        pending.add(new Upload(x * SIDE, y * SIDE, pixels));
        return tile;
    }

    public synchronized Upload poll() { return pending.poll(); }

    public static final class Upload {
        public final int x, y;
        public final int[] pixels;

        private Upload(int x, int y, int[] pixels) {
            this.x = x;
            this.y = y;
            this.pixels = pixels;
        }
    }
}
