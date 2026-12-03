package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class PotteryLayoutTest {
    private final Pottery jug = Pottery.jug();
    private final Pottery plate = new Pottery(Collections.singletonList(new PotteryDisc(1, 8)));

    @Test public void occupiedCornerUsesClickedSideOnlyWhenSneaking() {
        PotteryLayout layout = new PotteryLayout().with(0, jug);
        assertEquals(-1, layout.destination(jug, .25, .25, false, 1, 0));
        assertEquals(1, layout.destination(jug, .25, .25, true, 1, 0));
        assertEquals(3, layout.destination(jug, .25, .25, true, 0, 1));
        assertEquals(-1, layout.hit(.75, .75));
        assertEquals(0, layout.hit(.25, .25));
    }
    @Test public void edgePlateBlocksOnlyTheTwoOverlappingCorners() {
        PotteryLayout layout = new PotteryLayout().with(4, plate);
        assertEquals(4, layout.hit(.5, .15));
        assertFalse(layout.fits(0, jug));
        assertFalse(layout.fits(1, jug));
        assertTrue(layout.fits(2, jug));
        assertTrue(layout.fits(3, jug));
        assertEquals(5, layout.destination(plate, .5, .15, true, 0, 0));
    }
    @Test public void historicalCenteredVesselKeepsItsWholeFootprintUntilPickedUp() {
        PotteryLayout layout = new PotteryLayout().with(PotteryLayout.CENTER, jug);
        assertEquals(PotteryLayout.CENTER, layout.hit(.25, .25));
        assertFalse(layout.fits(0, jug));
        assertEquals(-1, layout.with(PotteryLayout.CENTER, null).first());
    }
}
