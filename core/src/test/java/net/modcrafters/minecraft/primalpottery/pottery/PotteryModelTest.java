package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;
import static org.junit.Assert.*;

public class PotteryModelTest {
    @Test
    public void editingANarrowShoulderLimitsTheHollowOnBothSides() {
        List<PotteryDisc> rings = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            rings.add(new PotteryDisc(1, i == 4 ? 2 : 7, 7));
        }
        Pottery.sealTemplate(rings);
        assertEquals(Arrays.asList(5D, 5D, 1D, 1D, 0D, 1D, 1D, 5D, 0D),
                rings.stream().map(PotteryDisc::innerRadius).collect(Collectors.toList()));
        List<PotteryDisc> sealed = new ArrayList<>(rings);
        Pottery.sealTemplate(rings);
        assertEquals(sealed, rings);
    }

    @Test
    public void classificationUsesTheOpeningAndWidestOutsideDiameter() {
        assertEquals(PotteryType.POT, vessel(5).classify().type());
        assertEquals(PotteryType.JAR, vessel(4.95).classify().type());
        assertEquals(PotteryType.JAR, vessel(2.75).classify().type());
        assertEquals(PotteryType.JUG, vessel(2.7).classify().type());
    }

    @Test
    public void capacityUsesSliceAreaAndHeightUntilTheFirstSolidFloor() {
        Pottery pottery = new Pottery(Arrays.asList(
                new PotteryDisc(1, 4, 3),
                new PotteryDisc(2, 4, 2),
                new PotteryDisc(1, 4, 0),
                new PotteryDisc(4, 4, 2),
                new PotteryDisc(1, 4, 0)
        ));
        assertEquals(PotteryType.JAR, pottery.classify().type());
        assertEquals(35, pottery.classify().volume());
    }

    @Test
    public void changingTheHollowStillMattersNearMaximumCapacity() {
        for (Pottery.Size size : Pottery.Size.values()) {
            double radius = size.radius();
            double inner = radius - Pottery.TEMPLATE_WALL;
            int openHeight = size.units - 1;
            PotteryDisc floor = new PotteryDisc(1, radius);
            Pottery full = new Pottery(size, Arrays.asList(new PotteryDisc(openHeight, radius, inner), floor));
            Pottery shorter = new Pottery(size, Arrays.asList(new PotteryDisc(openHeight - 1, radius, inner), floor));
            Pottery narrower = new Pottery(size, Arrays.asList(new PotteryDisc(openHeight, radius, inner - 1), floor));
            Pottery nearlyFull = new Pottery(size, Arrays.asList(new PotteryDisc(openHeight, radius, inner - 0.00001), floor));
            assertEquals(size.maxVolume, full.classify().volume());
            assertEquals(Math.round(size.maxVolume * (openHeight - 1.0) / openHeight), shorter.classify().volume());
            assertEquals(Math.round(size.maxVolume * Math.pow((inner - 1) / inner, 2)), narrower.classify().volume());
            assertEquals(size.maxVolume - 1, nearlyFull.classify().volume());
        }
    }

    @Test
    public void platesNeedEightyPercentOfTheSmallRadiusAndHaveNoCapacityOrLid() {
        Pottery plate = new Pottery(Arrays.asList(new PotteryDisc(2, 6.4, 4), new PotteryDisc(1, 4)));
        assertEquals(new Pottery.Info(PotteryType.PLATE, 0), plate.classify());
        assertNull(plate.cover());
        Pottery narrow = new Pottery(Arrays.asList(new PotteryDisc(2, 6.39, 4), new PotteryDisc(1, 4)));
        assertFalse(narrow.isPlate());
        assertTrue(narrow.classify().volume() > 0);
        assertTrue(narrow.fitSavedPlate().isPlate());
    }

    @Test
    public void thinWallIsALump() {
        Pottery pottery = new Pottery(Arrays.asList(new PotteryDisc(2, 0.4, 0)));
        assertEquals(PotteryType.LUMP_THIN, pottery.classify().type());
    }

    @Test
    public void missingBottomIsAPipe() {
        Pottery pottery = new Pottery(Arrays.asList(
                new PotteryDisc(2, 4, 2), new PotteryDisc(1, 0), new PotteryDisc(1, 4)
        ));
        assertEquals(PotteryType.LUMP_NO_BOTTOM, pottery.classify().type());
    }

    @Test
    public void solidClayIsALump() {
        Pottery pottery = new Pottery(Arrays.asList(new PotteryDisc(2, 4, 0), new PotteryDisc(2, 4, 0)));
        assertEquals(PotteryType.LUMP, pottery.classify().type());
    }

    @Test
    public void wheelWithoutATemplateThrowsAJug() {
        Pottery jug = Pottery.formed(null);
        assertEquals(PotteryType.JUG, jug.classify().type());
        assertEquals(jug.discs(), Pottery.display().discs());
        assertTrue(jug.discs().get(0).innerRadius() > 1);
        assertTrue(jug.discs().stream().mapToDouble(PotteryDisc::radius).max().orElse(0) > 5);
    }

    @Test
    public void shapedIsTheOnlyLerp() {
        assertEquals(4, Pottery.BLANK_RADIUS, 0);
        Pottery target = new Pottery(Arrays.asList(new PotteryDisc(1, 3, 1)));
        Pottery blank = Pottery.shaped(null, target, 0);
        assertEquals(1, blank.discs().get(0).height(), 0.0001);
        assertEquals(4, blank.discs().get(0).radius(), 0.0001);
        assertEquals(0, blank.discs().get(0).innerRadius(), 0.0001);
        Pottery half = Pottery.shaped(null, target, 0.5);
        assertEquals(3.5, half.discs().get(0).radius(), 0.0001);
        assertEquals(0.5, half.discs().get(0).innerRadius(), 0.0001);
        assertSame(target, Pottery.shaped(null, target, 1));
        assertSame(target, Pottery.shaped(null, target, 2));
        assertEquals(blank.discs(), Pottery.shaped(null, target, -0.2).discs());

        Pottery start = new Pottery(Arrays.asList(new PotteryDisc(1, 2, 0)));
        Pottery wider = new Pottery(Arrays.asList(new PotteryDisc(1, 4, 2)));
        assertEquals(start.discs(), Pottery.shaped(start, wider, 0).discs());
        Pottery mid = Pottery.shaped(start, wider, 0.5);
        assertEquals(3, mid.discs().get(0).radius(), 0.0001);
        assertEquals(1, mid.discs().get(0).innerRadius(), 0.0001);

        Pottery stacked = new Pottery(Arrays.asList(new PotteryDisc(2, 1, 0), new PotteryDisc(2, 5, 0)));
        Pottery pair = new Pottery(Arrays.asList(new PotteryDisc(2, 4, 2), new PotteryDisc(2, 4, 2)));
        Pottery held = Pottery.shaped(stacked, pair, 0);
        assertEquals(1, held.discs().get(0).radius(), 0.0001);
        assertEquals(5, held.discs().get(1).radius(), 0.0001);

        Pottery edge = new Pottery(Arrays.asList(new PotteryDisc(1, 1), new PotteryDisc(1, 5)));
        Pottery tall = new Pottery(Arrays.asList(new PotteryDisc(2, 4)));
        assertEquals(5, Pottery.shaped(edge, tall, 0).discs().get(0).radius(), 0.0001);

        Pottery vase = Pottery.shaped(null, Pottery.formed(null), 0.5);
        assertEquals(3.7, vase.discs().get(0).radius(), 0.0001);
        assertEquals(Pottery.formed(null).discs().size(), vase.discs().size());
        assertTrue(Pottery.validProfile(vase.discs()));
        assertTrue(Pottery.validProfile(Pottery.shaped(stacked, pair, 0.5).discs()));
        assertEquals(Pottery.formed(null).discs(), Pottery.shaped(null, Pottery.formed(null), 1).discs());
    }

    @Test
    public void wheelFormsTheInstalledTemplate() {
        Pottery template = new Pottery(Arrays.asList(new PotteryDisc(1, 3, 1)));
        assertEquals(template, Pottery.formed(template));
        assertEquals(3, Pottery.formed(template).discs().get(0).radius(), 0.0001);
        assertEquals(1, Pottery.formed(template).discs().get(0).innerRadius(), 0.0001);
    }

    @Test
    public void largeLidSpansEvenAThickRim() {
        Pottery broad = new Pottery(Pottery.Size.LARGE, Arrays.asList(new PotteryDisc(8, 15, 5), new PotteryDisc(1, 12)));
        assertEquals(15, broad.cover().radius(), 0.0001);
        assertEquals(broad.cover().radius(), broad.lidDisc().radius(), 0.0001);
    }

    @Test
    public void lidCopiesTheRimAndLeavesTheProfile() {
        Pottery pottery = new Pottery(Arrays.asList(
                new PotteryDisc(1, 0, 0),
                new PotteryDisc(2, 4, 2),
                new PotteryDisc(3, 5, 3),
                new PotteryDisc(1, 5, 0)
        ));
        int volume = pottery.classify().volume();
        PotteryDisc lid = pottery.lidDisc();
        assertEquals(Pottery.PIXEL, lid.height(), 0.0001);
        assertEquals(2 + Pottery.PIXEL / 2.0, lid.radius(), 0.0001);
        assertEquals(0, lid.innerRadius(), 0.0001);
        assertEquals(pottery.discs(), pottery.drawDiscs(true));
        assertEquals(pottery.discs(), pottery.drawDiscs(false));
        assertEquals(volume, pottery.classify().volume());
        Pottery.Cover cover = pottery.cover();
        assertEquals(1 + 2 + 3 + 1, cover.top(), 0.0001);
        assertEquals(2, cover.layer(), 0.0001);
        assertEquals(3, cover.radius(), 0.0001);

        Pottery lump = new Pottery(Arrays.asList(new PotteryDisc(2, 4, 0), new PotteryDisc(2, 4, 0)));
        assertNull(lump.lidDisc());
        assertEquals(lump.discs(), lump.drawDiscs(true));
        assertNull(new Pottery(Arrays.asList(new PotteryDisc(2, 0.4, 0))).lidDisc());
    }

    private static Pottery vessel(double opening) {
        return new Pottery(Arrays.asList(
                new PotteryDisc(1, opening + 0.5, opening),
                new PotteryDisc(2, 5.5, 3),
                new PotteryDisc(1, 5)
        ));
    }
}
