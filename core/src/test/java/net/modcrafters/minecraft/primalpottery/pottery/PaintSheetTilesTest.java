package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class PaintSheetTilesTest {
    @Test public void tileKeepsItsPixelsAndCoordinatesWhenTheSheetFills() {
        PaintSheetTiles sheet = new PaintSheetTiles();
        int[] palette = PaintSheetTiles.palette(128, 128, (x, y) -> 0xff000000 | x << 8 | y);
        FacePaint first = FacePaint.EMPTY.with(0, 0);
        PaintedVessel.PaintTile original = sheet.reserve(first, palette);
        PaintSheetTiles.Upload upload = sheet.poll();
        assertEquals(0, upload.x);
        assertEquals(0, upload.y);
        assertEquals(0xff000810, upload.pixels[0]);
        assertEquals(0, upload.pixels[1]);
        for (int i = 1; i < FacePaint.CELLS; i++) {
            assertNotNull(sheet.reserve(FacePaint.EMPTY.with(i, 0), palette));
        }
        assertNull(sheet.reserve(FacePaint.EMPTY.with(0, 1), palette));
        assertSame(original, sheet.reserve(first, palette));
    }

    @Test public void eraseAndTranslucentPaletteEntriesKeepTheUnderlyingClay() {
        char[] pixels = new char[FacePaint.CELLS];
        Arrays.fill(pixels, 'A');
        FacePaint opaque = FacePaint.read(new String(pixels));
        int unpainted = clayFaces(FacePaint.EMPTY, 0xffffffff);
        assertTrue(clayFaces(opaque, 0xffffffff) < unpainted);
        assertEquals(unpainted, clayFaces(opaque.with(0, FacePaint.ERASE), 0xffffffff));
        assertEquals(unpainted, clayFaces(opaque, 0x7fffffff));
    }

    private static int clayFaces(FacePaint paint, int color) {
        PaintedVessel.PaintTile tile = new PaintSheetTiles().reserve(paint, new int[]{color});
        int[] count = {0};
        new PaintedVessel(Pottery.jug().withPaint(paint), (a, b, c, d, ink) -> {
            if (ink == PaintedVessel.CLAY) count[0]++;
        }, tile);
        return count[0];
    }
}
