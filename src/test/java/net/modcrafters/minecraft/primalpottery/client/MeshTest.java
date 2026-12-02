package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class MeshTest {
    @Test
    void vanillaAppleIconProducesRedPaintAndBareClay() throws java.io.IOException {
        try (var stream = MeshTest.class.getResourceAsStream("/assets/minecraft/textures/item/apple.png")) {
            var apple = javax.imageio.ImageIO.read(stream);
            int[] pixels = new int[256];
            ItemIconStamp.sampleFrame(pixels, apple::getRGB, 0, 0, apple.getWidth(), apple.getHeight(), -1);
            var paint = net.modcrafters.minecraft.primalpottery.pottery.FacePaint.read(ItemIconStamp.quantize(pixels));
            assertEquals(-1, paint.color(0));
            assertTrue(paint.pixels().chars().filter(c -> c == 'A' + net.minecraft.world.item.DyeColor.RED.getId()).count() > 20);
        }
    }

    @Test
    void stampSamplesTheSpriteFrameAndTintInPaintingTableOrder() {
        int[] pixels = new int[256];
        var sheet = new java.awt.image.BufferedImage(32, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        sheet.setRGB(31, 33, -1);
        int tint = 0xff000000 | net.modcrafters.minecraft.primalpottery.pottery.PaintColors.rgb(11);
        ItemIconStamp.sampleFrame(pixels, sheet::getRGB, 0, 32, 32, 32, tint);
        assertEquals(".".repeat(15) + "L" + ".".repeat(240), ItemIconStamp.quantize(pixels));
        assertEquals(tint, ItemIconStamp.composite(tint, 0, -1));
        assertEquals(0xff80007f, ItemIconStamp.composite(0xff0000ff, 0x80ff0000, -1));
        assertTrue(ItemIconStamp.spriteVertex(net.minecraft.core.Direction.SOUTH, 1, 1, 8.5f/16));
        assertFalse(ItemIconStamp.spriteVertex(net.minecraft.core.Direction.SOUTH, 1, 1, 1));
    }

    @Test
    void platterMarksStayOnTheLipAtTheSixServingBoundariesAndSampleOnlyClay() {
        for (double inner : new double[]{0, 12, 15.5}) {
            var platter = new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(3, 16, inner), new PotteryDisc(1, 12)));
            var body = new Mesh();
            body.vessel(0, 0, 0, platter.discs(), Mesh.Texture.FIRED_CLAY);
            var quads = Mesh.placedVessel(0, 0, platter, 1).quads();
            var marks = quads.subList(body.quads().size(), quads.size());
            int[] facets = new int[6];
            for (var q : marks) {
                assertTrue(q.ny > 0.9);
                for (int i = 0; i < 4; i++) {
                    double angle = Math.atan2(q.z[i], q.x[i]);
                    double radial = Math.hypot(q.x[i], q.z[i]) * Math.cos(Math.IEEEremainder(angle, Math.PI / 4)) / Math.cos(Math.PI / 8);
                    assertTrue(radial >= Math.max(inner, 16 * 0.77) && radial < 16);
                    assertTrue(q.y[i] >= platter.height() && q.y[i] < platter.height() + 0.1);
                    assertTrue(q.u[i] >= 0 && q.u[i] <= 16 && q.v[i] >= 0 && q.v[i] <= 16);
                }
                double peak = Math.atan2(q.z[2], q.x[2]);
                int left = PlatterSegments.at(Math.cos(peak - 0.01), Math.sin(peak - 0.01));
                int right = PlatterSegments.at(Math.cos(peak + 0.01), Math.sin(peak + 0.01));
                assertEquals((left + 1) % 6, right);
                facets[right]++;
            }
            for (int count : facets) assertEquals(4, count);
        }
    }

    @Test
    void placedFacesUseTheWindingOfBothTriangles() {
        var mesh = new Mesh();
        mesh.boxFace(0, 0, 0, 2, 2, 0, Direction.SOUTH, Mesh.Texture.FIRED_CLAY);
        var quad = mesh.quads().getFirst();
        quad.z[3] = 2; // The second triangle now faces sideways as well as forward.
        var faces = mesh.placedFaces();
        assertSame(quad, faces.visibleFrom(new Vec3(1, 1, 4)).iterator().next());
        assertTrue(faces.visibleFrom(new Vec3(20, 1, -9)).iterator().hasNext());
        assertFalse(faces.visibleFrom(new Vec3(1, 1, -12)).iterator().hasNext());
    }

    @Test
    void repeatedCornerOnARimFacetDoesNotHideItsVisibleTriangle() {
        var mesh = new Mesh();
        mesh.boxFace(0, 0, 0, 2, 2, 0, Direction.SOUTH, Mesh.Texture.FIRED_CLAY);
        var quad = mesh.quads().getFirst();
        quad.x[3] = quad.x[2];
        var faces = mesh.placedFaces();
        for (double z : new double[]{-3.2, 0, 1}) {
            assertSame(quad, faces.visibleFrom(new Vec3(1, 1, z)).iterator().next());
        }
        assertFalse(faces.visibleFrom(new Vec3(1, 1, -5)).iterator().hasNext());
    }

    @Test
    void firedMeshesShareGeometryAcrossDesignsAndKeepPositionsSeparate() {
        Pottery jug = Pottery.jug();
        Mesh plain = Mesh.firedVessel(0, 0, 0, jug);
        assertSame(plain, Mesh.firedVessel(0, 0, 0, PotteryTags.load(PotteryTags.save(jug))));
        assertNotSame(plain, Mesh.firedVessel(8, 0, 0, jug));
        var custom = new Pottery(jug.size(), jug.discs(), jug.paint().with(48, 3));
        assertSame(plain, Mesh.placedVessel(0, 0, custom, 1));
        assertSame(plain, Mesh.firedVessel(0, 0, 0, custom));
        var plate = new Pottery(List.of(new PotteryDisc(2, 8, 6), new PotteryDisc(1, 7, 0)));
        var full = Mesh.placedVessel(0, 0, plate, 1);
        float fullX = full.quads().getFirst().x[0];
        var narrow = Mesh.placedVessel(0, 0, plate, 0.75);
        assertTrue(Math.abs(fullX) > 0.01F);
        assertEquals(fullX * 0.75F, narrow.quads().getFirst().x[0], 1e-5F);
        assertEquals(fullX, full.quads().getFirst().x[0]);
    }

    @Test
    void platePaintSpansFloorInnerWallAndRimOnAllEightSectors() {
        var plate = new Pottery(List.of(new PotteryDisc(2, 8, 6), new PotteryDisc(1, 7, 0)));
        assertEquals(4, plate.paintColumns());
        assertEquals(16, new Pottery(List.of(new PotteryDisc(4, 8, 0))).paintColumns());
        var faces = PotteryPaint.overlay(new Mesh(), 0, 0, 0, plate).quads();
        for (int col = 0; col < 4; col++) {
            float v = col + 0.5F;
            var sector = faces.stream().filter(q -> q.v[0] == v).toList();
            assertEquals(8, sector.stream().filter(q -> q.u[0] == 0 && q.x[0] == 0 && q.z[0] == 0
                    && Math.abs(q.y[0] - 1) < 0.02).count());
            assertEquals(8, sector.stream().filter(q -> q.u[3] == 16 && Math.abs(q.y[3] - 3) < 0.02).count());
            assertTrue(sector.stream().anyMatch(q -> q.ny == 0 && q.y[3] > q.y[0]));
        }
        var ink = plate.paint().with(0, 4).with(63, 9);
        var painted = new Pottery(plate.size(), plate.discs(), ink);
        var vessel = Mesh.firedVessel(0, 0, 0, painted);
        var first = PaintLayer.of(vessel, painted, 1);
        var edited = painted.withPaint(ink.with(2, 1));
        var preview = PotteryPreview.rotatablePot(edited, 124, 98, 30);
        assertSame(vessel, preview.mesh());
        assertSame(first.surface(), preview.paint().surface());
        assertEquals(edited.paint(), preview.withTilt(45).paint().pattern());
        assertNotEquals(first.pattern(), preview.paint().pattern());
        assertNull(PaintLayer.of(vessel, plate, 1));
    }

    @Test
    void customPaintWrapsEachExteriorFaceOnceAcrossTheMiddleOfTheVessel() {
        var plain = Pottery.jug();
        var painted = plain.withPaint(plain.paint().with(120, 3));
        var mesh = Mesh.placedVessel(8, 24, painted, 1);
        assertTrue(mesh.quads().stream().noneMatch(quad -> quad.texture == Mesh.Texture.PIGMENT));
        assertSame(mesh, Mesh.firedVessel(8, 0, 24, painted));
        int faces = 0;
        double middle = painted.height() * 0.48;
        for (var quad : PotteryPaint.overlay(mesh, 8, 0, 24, painted).quads()) {
            assertTrue(quad.nx * (quad.x[0] - 8) + quad.nz * (quad.z[0] - 24) > 0);
            assertTrue(quad.v[3] < quad.v[0]);
            assertEquals(0F, quad.u[0]);
            assertEquals(16F, quad.u[1]);
            if (quad.y[0] <= middle && quad.y[3] > middle) {
                faces++;
            }
        }
        assertEquals(8, faces);
    }

    @Test
    void wheelAtlasUsesOneTexelPerModelUnitOnEveryFace() {
        WheelModel wheel = WheelModel.load();
        for (Mesh mesh : List.of(wheel.stand(), wheel.spinning())) {
            assertFalse(mesh.quads().isEmpty());
            for (Mesh.Quad quad : mesh.quads()) {
                for (int i = 0; i < 4; i++) {
                    assertTrue(quad.u[i] >= 0 && quad.u[i] <= 16 && quad.v[i] >= 0 && quad.v[i] <= 16);
                    for (int j = i + 1; j < 4; j++) {
                        double length = Math.hypot(Math.hypot(quad.x[i] - quad.x[j], quad.z[i] - quad.z[j]), quad.y[i] - quad.y[j]);
                        double texels = Math.hypot(quad.u[i] - quad.u[j], quad.v[i] - quad.v[j]) * WheelModel.ATLAS_SIZE / 16;
                        assertEquals(length, texels, 1e-4);
                    }
                }
            }
        }
    }

    @Test
    void stackedDiscsShareOneShell() {
        List<PotteryDisc> discs = new ArrayList<>();
        for (int index = 0; index < 24; index++) {
            discs.add(new PotteryDisc(0.5, 5.5, 0));
        }
        Mesh mesh = new Mesh();
        mesh.vessel(16, 28, 16, discs, Mesh.Texture.CLAY);
        long interior = mesh.quads().stream()
                .filter(quad -> quad.ny != 0 && quad.y[0] > 28.01F && quad.y[0] < 39.99F)
                .count();
        assertEquals(0, interior);
        assertEquals(16, mesh.quads().size());
    }

    @Test
    void potWallsFaceOutward() {
        Mesh mesh = new Mesh();
        mesh.vessel(16, 0, 16, List.of(new PotteryDisc(4, 5, 3)), Mesh.Texture.CLAY);
        for (Mesh.Quad quad : mesh.quads()) {
            float ax = quad.x[1] - quad.x[0];
            float ay = quad.y[1] - quad.y[0];
            float az = quad.z[1] - quad.z[0];
            float bx = quad.x[2] - quad.x[1];
            float by = quad.y[2] - quad.y[1];
            float bz = quad.z[2] - quad.z[1];
            float nx = ay * bz - az * by;
            float ny = az * bx - ax * bz;
            float nz = ax * by - ay * bx;
            assertTrue(nx * quad.nx + ny * quad.ny + nz * quad.nz > 0);
        }
    }

    @Test
    void openShoulderEasesAcrossThePot() {
        Mesh mesh = new Mesh();
        mesh.vessel(0, 0, 0, List.of(new PotteryDisc(2, 6, 2), new PotteryDisc(2, 3, 1)), Mesh.Texture.CLAY);
        for (Mesh.Quad quad : mesh.quads()) {
            assertTrue(facesOut(quad));
            boolean flat = quad.y[0] == quad.y[1] && quad.y[1] == quad.y[2] && quad.y[2] == quad.y[3];
            if (flat) {
                assertTrue(quad.y[0] == 0 || quad.y[0] == 4);
            }
        }
        assertEquals(3, maxRadiusBetween(mesh, -0.01F, 0.05F), 0.05F);
        assertEquals(6, maxRadiusBetween(mesh, 3.95F, 4.05F), 0.05F);
        float early = maxRadiusBetween(mesh, 0.9F, 1.1F);
        assertTrue(early > 3.2F && early < 4.5F);
        float mid = maxRadiusBetween(mesh, 1.9F, 2.1F);
        assertTrue(mid > 4.0F && mid < 5.0F);
    }

    @Test
    void smoothingPreservesWallThicknessAcrossShouldersAndFloors() {
        List<PotteryDisc> rings = new ArrayList<>(List.of(
                new PotteryDisc(1, 8, 6), new PotteryDisc(1, 8, 6), new PotteryDisc(1, 6, 4),
                new PotteryDisc(1, 6, 4), new PotteryDisc(1, 8, 1), new PotteryDisc(1, 2),
                new PotteryDisc(1, 7, 5), new PotteryDisc(1, 7, 5), new PotteryDisc(1, 8)));
        Pottery.sealTemplate(rings);
        var outer = Mesh.silhouette(rings, false);
        var inner = Mesh.silhouette(rings, true);
        for (double y = 0; y <= rings.size(); y += 0.03125) {
            double hole = inner.applyAsDouble(y);
            assertTrue(hole == 0 || outer.applyAsDouble(y) - hole >= 2 - 1e-6);
        }
    }

    @Test
    void footWhereTheCavityOpensStaysSharp() {
        Mesh mesh = new Mesh();
        mesh.vessel(0, 0, 0, List.of(new PotteryDisc(2, 6, 2), new PotteryDisc(2, 3)), Mesh.Texture.CLAY);
        int steps = 0;
        for (Mesh.Quad quad : mesh.quads()) {
            boolean flat = quad.y[0] == quad.y[1] && quad.y[1] == quad.y[2] && quad.y[2] == quad.y[3];
            if (!flat || quad.y[0] != 2) {
                continue;
            }
            float mx = (quad.x[0] + quad.x[1] + quad.x[2] + quad.x[3]) / 4.0F;
            float mz = (quad.z[0] + quad.z[1] + quad.z[2] + quad.z[3]) / 4.0F;
            if (Math.hypot(mx, mz) < 2.5F) {
                continue;
            }
            steps++;
            assertEquals(0, quad.ny, 0.001F);
            assertTrue(mx * quad.nx + mz * quad.nz > 0);
        }
        assertEquals(8, steps);
    }

    @Test
    void zeroWidthWallsDoNotProduceFaces() {
        Mesh mesh = new Mesh();
        mesh.vessel(0, 0, 0, List.of(
                new PotteryDisc(1, 3, 3),
                new PotteryDisc(1, 3, 4),
                new PotteryDisc(1, 3)
        ), Mesh.Texture.CLAY);

        assertEquals(16, mesh.quads().size());
        for (Mesh.Quad quad : mesh.quads()) {
            for (float y : quad.y) {
                assertTrue(y <= 1);
            }
        }
    }

    @Test
    void screenTopIsTheTopOfThePot() {
        Mesh mesh = new Mesh();
        mesh.vessel(0, 0, 0, List.of(new PotteryDisc(2, 6), new PotteryDisc(2, 2)), Mesh.Texture.CLAY);
        assertEquals(2.0, maxRadiusBetween(mesh, -0.01F, 0.05F), 0.05);
        assertEquals(6.0, maxRadiusBetween(mesh, 3.95F, 4.05F), 0.05);
        float mid = maxRadiusBetween(mesh, 1.9F, 2.1F);
        assertTrue(mid > 3.0F && mid < 5.0F);
    }

    @Test
    void placementPreviewFillsTheInsetAndKeepsEveryPotInViewAsItTurns() {
        int width = 80;
        int height = 88;
        for (Pottery.Size size : Pottery.Size.values()) {
            List<PotteryDisc> discs = List.of(new PotteryDisc(size.units, size.radius(), 0));
            PotteryPreview.Placement placement = PotteryPreview.placement(new Pottery(size, discs));
            assertEquals(size == Pottery.Size.SMALL ? 4 : 1, placement.centers().stream().distinct().count());
            PotteryPreview.Model initial = placement.frame(width, height, 35);
            for (float tilt : new float[] {10, 35, 75}) {
                PotteryPreview.Model model = placement.frame(width, height, tilt);
                for (int yaw = 0; yaw < 360; yaw += 15) {
                    PoseStack pose = new PoseStack();
                    pose.translate(width / 2F, height / 2F, 0);
                    //? if >=26.1 {
                    pose.scale(model.scale(), model.scale(), -model.scale());
                    //?} else
                    //pose.scale(model.scale(), -model.scale(), model.scale());
                    PotteryPreview.orient(pose, model, yaw);
                    float minY = height;
                    float maxY = 0;
                    Vector3f pixel = new Vector3f();
                    pose.last().pose().transformPosition(0, 0, 0, pixel);
                    assertEquals(width / 2F, pixel.x, 0.001F);
                    assertEquals(height / 2F + initial.offsetY(), pixel.y, 0.001F);
                    assertEquals(initial.scale(), model.scale());
                    for (int index = 0; index <= model.centers().size(); index++) {
                        boolean ground = index == model.centers().size();
                        var center = ground ? net.minecraft.world.phys.Vec3.ZERO : model.centers().get(index);
                        Mesh mesh = ground ? model.ground() : model.mesh();
                        for (Mesh.Quad quad : mesh.quads()) {
                            for (int v = 0; v < 4; v++) {
                                pose.last().pose().transformPosition((float) center.x + quad.x[v],
                                        quad.y[v], (float) center.z + quad.z[v], pixel);
                                assertTrue(pixel.x >= 0 && pixel.x <= width && pixel.y >= 0 && pixel.y <= height);
                                minY = Math.min(minY, pixel.y);
                                maxY = Math.max(maxY, pixel.y);
                            }
                        }
                    }
                    // The fixed zoom leaves more headroom when looking down from above.
                    assertTrue(maxY - minY >= height * (tilt == 35 ? 0.75 : 0.55));
                }
            }
        }
    }

    @Test
    void spinningPreviewStaysUprightInsideTheRecess() {
        int width = 51;
        int height = 70;
        PotteryPreview.Model model = PotteryPreview.model(
                List.of(new PotteryDisc(1, 2), new PotteryDisc(30, 5)), width, height
        );
        Vector3f position = new Vector3f();
        for (int spin = 0; spin < 360; spin += 15) {
            PoseStack pose = new PoseStack();
            pose.translate(width / 2.0F, height / 2.0F, 0);
            //? if >=26.1 {
            pose.scale(model.scale(), model.scale(), -model.scale());
            //?} else
            //pose.scale(model.scale(), -model.scale(), model.scale());
            PotteryPreview.orient(pose, model, spin);
            var matrix = pose.last().pose();
            float top = matrix.transformPosition(0, 31, 0, position).y;
            float bottom = matrix.transformPosition(0, 0, 0, position).y;
            assertTrue(top < bottom);
            for (Mesh.Quad quad : model.mesh().quads()) {
                for (int vertex = 0; vertex < 4; vertex++) {
                    matrix.transformPosition(quad.x[vertex], quad.y[vertex], quad.z[vertex], position);
                    assertTrue(position.x >= 2 && position.x <= width - 2);
                    assertTrue(position.y >= 2 && position.y <= height - 2);
                }
            }
        }
    }

    @Test
    void templateStandsOnEveryEdge() {
        Mesh mesh = new Mesh();
        mesh.edgeBoards(24, 28, List.of(new PotteryDisc(2, 4), new PotteryDisc(2, 6)), Mesh.Texture.TIMBER);
        assertTrue(reaches(mesh, 29, true, true));
        assertTrue(reaches(mesh, 29, false, true));
        assertTrue(reaches(mesh, 3, true, false));
        assertTrue(reaches(mesh, 3, false, false));
        for (Mesh.Quad quad : mesh.quads()) {
            float minX = quad.x[0];
            float maxZ = quad.z[0];
            float minZ = quad.z[0];
            for (int vertex = 1; vertex < 4; vertex++) {
                minX = Math.min(minX, quad.x[vertex]);
                maxZ = Math.max(maxZ, quad.z[vertex]);
                minZ = Math.min(minZ, quad.z[vertex]);
            }
            if (minX > 20) {
                assertTrue(minZ >= 14 && maxZ <= 18);
            }
        }
    }

    @Test
    void fullHeightTemplatesStandOnTheBlockHighThrowingHead() {
        for (Pottery.Size size : Pottery.Size.values()) {
            Pottery profile = new Pottery(size, List.of(new PotteryDisc(size.units, size.radius())));
            Mesh clay = WheelRenderer.clay(profile);
            float rim = size == Pottery.Size.SMALL ? 48 : 64;
            assertTrue(hasVertex(clay, 16, 32, 16));
            assertEquals(rim, maxY(clay));
            assertEquals(rim, maxY(WheelRenderer.pattern(profile)));
        }
    }

    @Test
    void stationaryGuideFollowsTheRadiusSweptByTheFinishedPot() {
        for (Pottery.Size size : Pottery.Size.values()) {
            double r = size.radius();
            Pottery pot = new Pottery(size, List.of(new PotteryDisc(2, r - 2, 2), new PotteryDisc(4, r, 4),
                    new PotteryDisc(1, r - 3)));
            Mesh clay = WheelRenderer.clay(pot);
            Mesh board = WheelRenderer.pattern(pot);
            assertEquals(maxY(clay), maxY(board), 1e-5);
            int contacts = 0;
            for (Mesh.Quad face : clay.quads()) {
                if (face.nx <= 0 || Math.abs(face.nz) > 1e-5 || face.x[0] <= 16 || face.y[0] == face.y[2]) {
                    continue;
                }
                for (int v = 0; v < 4; v++) {
                    double radius = Math.hypot(face.x[v] - 16, face.z[v] - 16);
                    assertTrue(hasVertex(board, 16 + radius, face.y[v], 16));
                    contacts++;
                }
            }
            assertTrue(contacts >= 8);
        }
    }

    private static boolean hasVertex(Mesh mesh, double x, double y, double z) {
        for (Mesh.Quad q : mesh.quads()) {
            for (int v = 0; v < 4; v++) {
                if (Math.abs(q.x[v] - x) < 1e-5 && Math.abs(q.y[v] - y) < 1e-5 && Math.abs(q.z[v] - z) < 1e-5) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean facesOut(Mesh.Quad quad) {
        float ax = quad.x[1] - quad.x[0];
        float ay = quad.y[1] - quad.y[0];
        float az = quad.z[1] - quad.z[0];
        float bx = quad.x[2] - quad.x[1];
        float by = quad.y[2] - quad.y[1];
        float bz = quad.z[2] - quad.z[1];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        return nx * quad.nx + ny * quad.ny + nz * quad.nz > 0;
    }

    private static float maxY(Mesh mesh) {
        float highest = Float.NEGATIVE_INFINITY;
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                highest = Math.max(highest, quad.y[vertex]);
            }
        }
        return highest;
    }

    private static float maxRadiusBetween(Mesh mesh, float low, float high) {
        float reach = 0;
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                float y = quad.y[vertex];
                if (y < low || y > high) {
                    continue;
                }
                reach = Math.max(reach, (float) Math.hypot(quad.x[vertex], quad.z[vertex]));
            }
        }
        return reach;
    }

    private static float reach(Mesh mesh, float low, float high) {
        float reach = 0;
        for (Mesh.Quad quad : mesh.quads()) {
            float midY = (quad.y[0] + quad.y[1] + quad.y[2] + quad.y[3]) / 4.0F;
            if (midY <= low || midY >= high) {
                continue;
            }
            for (int vertex = 0; vertex < 4; vertex++) {
                float x = quad.x[vertex];
                float z = quad.z[vertex];
                reach = Math.max(reach, (float) Math.hypot(x, z));
            }
        }
        return reach;
    }

    private static boolean reaches(Mesh mesh, float limit, boolean alongX, boolean high) {
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                float value = alongX ? quad.x[vertex] : quad.z[vertex];
                if (high ? value > limit : value < limit) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void lidSitsOnTheRimAndCavityStaysOpen() {
        Pottery pottery = new Pottery(List.of(
                new PotteryDisc(2, 4, 2),
                new PotteryDisc(4, 6, 5),
                new PotteryDisc(1, 6, 0)
        ));
        Mesh open = new Mesh();
        open.vessel(0, 0, 0, pottery.discs(), Mesh.Texture.CLAY);
        Mesh lidded = new Mesh();
        lidded.vessel(0, 0, 0, pottery.discs(), Mesh.Texture.CLAY);
        lidded.cover(0, 0, 0, pottery.cover(), Mesh.Texture.CLAY);
        float rimTop = maxY(open);
        float layer = (float) pottery.cover().layer();
        float lidBottom = Float.POSITIVE_INFINITY;
        boolean above = false;
        for (Mesh.Quad quad : lidded.quads()) {
            float min = quad.y[0];
            float max = quad.y[0];
            for (int vertex = 1; vertex < 4; vertex++) {
                min = Math.min(min, quad.y[vertex]);
                max = Math.max(max, quad.y[vertex]);
            }
            if (max > rimTop + 0.01F) {
                above = true;
                lidBottom = Math.min(lidBottom, min);
            }
        }
        assertTrue(above);
        assertEquals(rimTop + layer, lidBottom, 0.05);
        assertEquals(rimTop + layer + (float) Pottery.PIXEL * 2, maxY(lidded), 0.05);
        float plateTop = rimTop + layer + (float) Pottery.PIXEL;
        assertEquals((float) (pottery.cover().radius()), reach(lidded, rimTop + layer, plateTop), 0.05);
        assertTrue(reach(lidded, plateTop, maxY(lidded)) < reach(lidded, rimTop + layer, plateTop));

        Mesh cavity = new Mesh();
        cavity.cavity(0, 0, 0, pottery, pottery.classify().volume());
        assertFalse(cavity.quads().isEmpty());
        assertEquals(pottery.classify().volume(), new Pottery(pottery.discs()).classify().volume());
    }

    @Test
    void fluidSurfaceFollowsEachOpenDisc() {
        List<PotteryDisc> discs = List.of(
                new PotteryDisc(2, 4, 2),
                new PotteryDisc(4, 6, 5),
                new PotteryDisc(1, 6, 0)
        );
        Mesh mesh = new Mesh();
        mesh.cavity(0, 0, 0, new Pottery(discs), new Pottery(discs).classify().volume());
        assertFalse(mesh.quads().isEmpty());
        float rimTop = 7;
        float belly = 0;
        float mouth = 0;
        float highest = 0;
        float inset = (float) Mesh.FLUID_INSET;
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                float y = quad.y[vertex];
                float radius = (float) Math.hypot(quad.x[vertex], quad.z[vertex]);
                assertTrue(y < rimTop);
                assertTrue(y >= 1);
                assertTrue(radius <= 5 - inset + 0.02F);
                highest = Math.max(highest, y);
                if (y <= 1.01F) {
                    belly = Math.max(belly, radius);
                }
                if (y >= rimTop - inset - 0.02F && radius > 0.2F) {
                    mouth = Math.max(mouth, radius);
                }
            }
        }
        assertEquals(5 - inset, belly, 0.05F);
        assertEquals(2 - inset, mouth, 0.08F);
        assertEquals(rimTop - inset, highest, 0.02F);

        Mesh skipped = new Mesh();
        skipped.cavity(0, 0, 0, new Pottery(List.of(new PotteryDisc(2, 4, Mesh.FLUID_INSET), new PotteryDisc(1, 4, 0))), 1);
        assertEquals(0, skipped.quads().size());
    }

    @Test
    void liquidReachesTheRimAtEachSizeLimit() {
        for (Pottery.Size size : Pottery.Size.values()) {
            Pottery pot = new Pottery(size, List.of(new PotteryDisc(size.units - 1, size.radius(), size.radius() - 2),
                    new PotteryDisc(1, size.radius())));
            int limit = size == Pottery.Size.SMALL ? 1000 : 4000;
            assertEquals(limit, pot.classify().volume());
            Mesh half = new Mesh();
            half.cavity(0, 0, 0, pot, limit / 2);
            assertEquals(1 + (size.units - 1) / 2.0, maxY(half), 0.01);
            Mesh full = new Mesh();
            full.cavity(0, 0, 0, pot, limit);
            assertEquals(size.units - Mesh.FLUID_INSET, maxY(full), 0.01);
        }
    }

    @Test
    void partialFillStopsInTheCorrectSlice() {
        List<PotteryDisc> discs = List.of(new PotteryDisc(6, 5, 3), new PotteryDisc(1, 4));
        Pottery pot = new Pottery(discs);
        for (int amount : new int[] {1, 30}) {
            Mesh mesh = new Mesh();
            mesh.cavity(0, 0, 0, pot, amount);
            double surface = 1 + 6.0 * amount / pot.classify().volume();
            float highest = 0;
            for (Mesh.Quad quad : mesh.quads()) {
                for (float y : quad.y) {
                    highest = Math.max(highest, y);
                }
            }
            assertEquals(surface, highest, 0.0001);
        }
    }

    @Test
    void aFullBlockFaceUsesTheWholeSprite() {
        Mesh block = new Mesh();
        block.box(-16, -32, -16, 16, 0, 16, Mesh.Texture.DIRT);
        block.fitSprite();
        for (Mesh.Quad face : block.quads()) {
            assertEquals(16F, java.util.Collections.max(List.of(face.u[0], face.u[1], face.u[2], face.u[3])));
            assertEquals(16F, java.util.Collections.max(List.of(face.v[0], face.v[1], face.v[2], face.v[3])));
        }
    }

    @Test
    void wallsShareUnitNormalsAcrossTheShoulderAndAroundTheSeam() {
        Mesh pot = new Mesh();
        pot.vessel(16, 0, 8, List.of(new PotteryDisc(4, 5, 3), new PotteryDisc(8, 8, 6)), Mesh.Texture.FIRED_CLAY);
        var corners = new java.util.HashMap<Vector3f, Vector3f>();
        int shared = 0;
        int tilted = 0;
        for (Mesh.Quad face : pot.quads()) {
            if (face.y[0] == face.y[2]) {
                assertTrue(face.cornerNormals == null);
                assertEquals(1F, Math.abs(face.ny));
                continue;
            }
            assertTrue(face.cornerNormals != null);
            for (int vertex = 0; vertex < 4; vertex++) {
                int i = 3 * vertex;
                Vector3f normal = new Vector3f(face.cornerNormals[i], face.cornerNormals[i + 1], face.cornerNormals[i + 2]);
                assertEquals(1, normal.length(), 0.00001);
                assertTrue(normal.dot(face.nx, face.ny, face.nz) > 0);
                Vector3f previous = corners.put(new Vector3f(face.x[vertex], face.y[vertex], face.z[vertex]), normal);
                if (previous != null) {
                    assertTrue(previous.equals(normal, 0.00001F));
                    shared++;
                }
                if (Math.abs(normal.y) > 0.01F) {
                    tilted++;
                }
            }
        }
        assertTrue(shared > 16 && tilted > 0);
    }

    @Test
    void firedClayPixelsStaySquareOnEveryOctagonalFace() {
        Mesh pot = new Mesh();
        pot.vessel(24, 7, 8, List.of(new PotteryDisc(16, 8, 5)), Mesh.Texture.FIRED_CLAY);
        pot.fitSprite();
        int walls = 0;
        for (Mesh.Quad face : pot.quads()) {
            if (face.y[0] == face.y[2]) {
                continue;
            }
            walls++;
            double width = Math.hypot(face.x[0] - face.x[1], face.z[0] - face.z[1]);
            assertEquals(width / 2, Math.abs(face.u[0] - face.u[1]), 0.0001);
            assertEquals(8, face.v[0] - face.v[2], 0.0001);
        }
        assertEquals(16, walls);
    }

    @Test
    void clayPixelsStayBlockSized() {
        Mesh mesh = new Mesh();
        mesh.vessel(16, 0, 16, List.of(new PotteryDisc(12, 5.5, 0)), Mesh.Texture.CLAY);
        mesh.fitSprite();
        float minV = Float.POSITIVE_INFINITY;
        float maxV = Float.NEGATIVE_INFINITY;
        for (Mesh.Quad quad : mesh.quads()) {
            for (int vertex = 0; vertex < 4; vertex++) {
                assertTrue(quad.u[vertex] >= 0 && quad.u[vertex] <= 16);
                assertTrue(quad.v[vertex] >= 0 && quad.v[vertex] <= 16);
                if (quad.ny == 0) {
                    minV = Math.min(minV, quad.v[vertex]);
                    maxV = Math.max(maxV, quad.v[vertex]);
                }
            }
        }
        assertEquals(6, maxV - minV, 0.15F);
    }
}
