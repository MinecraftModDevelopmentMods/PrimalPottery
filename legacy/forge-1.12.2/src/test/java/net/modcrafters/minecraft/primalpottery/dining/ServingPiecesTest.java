package net.modcrafters.minecraft.primalpottery.dining;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ServingPiecesTest {
    @Test void sparseIconHasFourEqualEdibleAreasInEveryDirection() {
        int[] pixels = new int[256];
        for (int i : new int[]{0, 1, 2, 16, 227}) pixels[i] = 0xffce721e;
        // The almost invisible edge does not contribute to any of the four bites.
        pixels[15] = 0x08ffffff;
        for (Point approach : new Point[]{new Point(0, 0, 1), new Point(1, 0, 0)}) {
            for (double hand : new double[]{-1, 1}) {
                ServingPieces cut = new ServingPieces(pixels, approach, hand);
                assertTrue(cut.available);
                for (DiningMesh bite : cut.meshes) {
                    double top = 0;
                    for (DiningMesh.Face face : bite.faces) {
                        if (face.normal.y <= .99) continue;
                        Point diagonal = face.vertices[2].subtract(face.vertices[0]);
                        top += Math.abs(diagonal.x * diagonal.z);
                    }
                    assertEquals(5.0 / (256 * 4), top, 1e-10);
                }
            }
        }
        assertFalse(new ServingPieces(new int[256], Point.ZERO, 1).available);
        assertFalse(new ServingPieces(null, Point.ZERO, 1).available);
    }

    @Test void releaseCanOnlySwallowAfterAllFourBites() {
        Diner eater = new Diner(1, 100, 96, true, true, false);
        assertEquals(191, eater.lastSwallow());
        assertTrue(eater.beat(119, .79));
        assertTrue(eater.beat(191, .79));
        assertEquals(3, (int) eater.cycle(400));
        assertEquals(1, eater.lift(400), 1e-10);
    }
}
