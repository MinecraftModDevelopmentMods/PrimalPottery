package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class PaintedVesselTest {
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

    @Test public void contiguousRowsBecomeOneBandOnEachOfEightFlatFaces() {
        char[] pixels = FacePaint.EMPTY.pixels().toCharArray();
        Arrays.fill(pixels, 5 * 16, 11 * 16, 'C');
        Pottery cylinder = new Pottery(Arrays.asList(new PotteryDisc(12, 4, 3), new PotteryDisc(1, 4)));
        List<Integer> quads = new FaceCounter().model(cylinder.withPaint(FacePaint.read(new String(pixels))));
        assertEquals(8, quads.stream().filter(ink -> ink == 2).count());
    }
}
