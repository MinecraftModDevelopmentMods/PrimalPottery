package net.modcrafters.minecraft.primalpottery.painting;

import java.util.Collections;
import net.modcrafters.minecraft.primalpottery.pottery.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaintBrushTest {
    private final int[] dyes = new int[FacePaint.COLORS];
    private final PigmentTanks tanks = new PigmentTanks();
    private final PigmentTanks.Stock stock = new PigmentTanks.Stock() {
        public int count(int color) { return dyes[color]; }
        public void consume(int color, int count) { dyes[color] -= count; }
    };
    private final PaintBrush brush = new PaintBrush();

    @Test void stampChecksEveryPigmentBeforeSpendingAnyDye() {
        FacePaint pattern = FacePaint.EMPTY.with(0, 0).with(1, 0).with(2, 14);
        dyes[0] = 1;
        int[] shortage = new int[FacePaint.COLORS];
        PigmentTanks.Shortage report = (color, amount) -> shortage[color] = amount;
        assertEquals(14, tanks.stamp(FacePaint.EMPTY, pattern, stock, report));
        assertEquals(1, shortage[14]);
        assertEquals(0, shortage[0]);
        assertEquals(1, dyes[0]);
        assertEquals(0, tanks.get(0));
        dyes[14] = 1;
        assertEquals(-1, tanks.stamp(FacePaint.EMPTY, pattern, stock, report));
        assertEquals(0, dyes[0]);
        assertEquals(0, dyes[14]);
        assertEquals(98, tanks.get(0));
        assertEquals(99, tanks.get(14));
        assertEquals(-1, tanks.stamp(pattern, pattern, stock, report));
        assertEquals(98, tanks.get(0));
    }

    @Test void undoRestoresThePreviousPigmentOnlyWhenItCanBePaidFor() {
        Pottery original = Pottery.jug().withPaint(FacePaint.EMPTY.with(35, 18));
        Pottery erased = brush.apply(original, PaintBrush.stroke(35, FacePaint.ERASE), tanks, stock);
        assertEquals(FacePaint.ERASE, erased.paint().color(35));
        assertNull(brush.apply(erased, PaintBrush.UNDO, tanks, stock));
        dyes[4] = 1;
        Pottery restored = brush.apply(erased, PaintBrush.UNDO, tanks, stock);
        assertEquals(original.paint(), restored.paint());
        assertEquals(99, tanks.get(4));
        assertEquals(0, brush.undoCost());
    }

    @Test void platesOnlyAcceptFourColumnsOfSixteenRadialCells() {
        Pottery plate = new Pottery(Collections.singletonList(new PotteryDisc(1, 8)));
        tanks.set(14, 2);
        assertTrue(plate.isPlate());
        assertNull(brush.apply(plate, PaintBrush.stroke(64, 14), tanks, stock));
        Pottery painted = brush.apply(plate, PaintBrush.stroke(63, 14), tanks, stock);
        assertEquals(14, painted.paint().color(63));
        assertEquals(1, tanks.get(14));
        assertEquals(FacePaint.EMPTY, brush.apply(painted, PaintBrush.UNDO, tanks, stock).paint());
        assertEquals(1, tanks.get(14));
    }
}
