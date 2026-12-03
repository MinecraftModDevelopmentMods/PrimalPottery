package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class PaintedVesselTest {
    @Test public void curvedWallsKeepOneTextureScaleAcrossRings() {
        Pottery jug = Pottery.jug();
        new PaintedVessel(jug, (a, b, c, d, ink) -> {
            if (a.y == c.y || ink != PaintedVessel.CLAY) return;
            for (PaintedVessel.Vertex point : Arrays.asList(a, b, c, d)) {
                assertEquals(jug.height() / 2 - point.y * 16, point.v, .0001);
                assertTrue(point.u >= 0 && point.u <= 16);
            }
        });
    }

    private static final class FaceCounter extends BakedVessels<Integer> {
        int builds;
        @Override protected Integer bake(PaintedVessel.Vertex a, PaintedVessel.Vertex b,
                                         PaintedVessel.Vertex c, PaintedVessel.Vertex d, int pigment) {
            builds++;
            return pigment;
        }
    }

    @Test public void independentlyLoadedEqualProfilesShareABakeButDifferentPaintDoesNot() {
        FaceCounter counter = new FaceCounter();
        List<Integer> plain = counter.model(Pottery.jug());
        int built = counter.builds;
        assertSame(plain, counter.model(Pottery.jug()));
        assertEquals(built, counter.builds);
        assertTrue(plain.stream().allMatch(ink -> ink == PaintedVessel.CLAY));
        assertTrue(counter.model(PaintedVessel.SAMPLE).stream().anyMatch(ink -> ink >= 0));
    }

    @Test public void platePaintRepeatsOneRadialCellAroundAllEightSectors() {
        Pottery plate = new Pottery(Arrays.asList(new PotteryDisc(1, 8))).withPaint(FacePaint.EMPTY.with(63, 14));
        int[] painted = {0};
        new PaintedVessel(plate, (a, b, c, d, ink) -> {
            if (ink == PaintedVessel.CLAY) return;
            assertEquals(14, ink);
            assertTrue(a.y > plate.height() / 32);
            assertEquals(a.y, d.y, 0.00001);
            assertTrue(Math.hypot(d.x - .5, d.z - .5) > Math.hypot(a.x - .5, a.z - .5));
            painted[0]++;
        });
        assertEquals(8, painted[0]);
    }

    @Test public void contiguousRowsBecomeOneBandOnEachOfEightFlatFaces() {
        char[] pixels = FacePaint.EMPTY.pixels().toCharArray();
        Arrays.fill(pixels, 5 * 16, 11 * 16, 'C');
        Pottery cylinder = new Pottery(Arrays.asList(new PotteryDisc(12, 4, 3), new PotteryDisc(1, 4)));
        List<Integer> quads = new FaceCounter().model(cylinder.withPaint(FacePaint.read(new String(pixels))));
        assertEquals(8, quads.stream().filter(ink -> ink == 2).count());
    }

    @Test public void texturedPaintUsesOneQuadPerSideOnAStraightWallAndKeepsTheDesignUpright() {
        Pottery cylinder = new Pottery(Arrays.asList(new PotteryDisc(12, 4, 3), new PotteryDisc(1, 4)));
        int[] painted = {0};
        PaintedVessel.Faces inspect = (a, b, c, d, ink) -> {
            if (ink == PaintedVessel.CLAY) return;
            assertEquals(PaintedVessel.PAINT_TEXTURE, ink);
            assertEquals(2, a.u, 0.0001);
            assertEquals(3, b.u, 0.0001);
            assertEquals(6, a.v, 0.0001);
            assertEquals(5, d.v, 0.0001);
            assertTrue(a.y < d.y);
            painted[0]++;
        };
        new PaintedVessel(cylinder.withPaint(PaintedVessel.SAMPLE.paint()), inspect, new PaintedVessel.PaintTile(2, 5, 1, false));
        assertEquals(8, painted[0]);
    }
}
