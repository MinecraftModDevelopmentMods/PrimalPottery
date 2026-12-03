package net.modcrafters.minecraft.primalpottery.client;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import net.minecraft.world.phys.Vec3;

/** Face planes for the back-face-culled render pass of a finished, placed pot. */
final class PlacedFaces {
    // Camera bobbing shifts the projected eye by up to 0.1 blocks after the camera position is read.
    private static final double EYE_MARGIN = 4.0; // 1/8 block in the mesh's 32 units per block.
    private final Face[] faces;

    PlacedFaces(List<Mesh.Quad> quads) {
        faces = new Face[quads.size()];
        for (int i = 0; i < faces.length; i++) {
            Mesh.Quad q = quads.get(i);
            faces[i] = new Face(q, Plane.triangle(q, 1, 2), Plane.triangle(q, 2, 3));
        }
    }

    Iterable<Mesh.Quad> visibleFrom(Vec3 eye) {
        return () -> new Iterator<>() {
            int index = findNext(0);

            private int findNext(int start) {
                while (start < faces.length && !faces[start].visibleFrom(eye)) start++;
                return start;
            }

            @Override
            public boolean hasNext() {
                return index < faces.length;
            }

            @Override
            public Mesh.Quad next() {
                if (!hasNext()) throw new NoSuchElementException();
                Mesh.Quad quad = faces[index].quad;
                index = findNext(index + 1);
                return quad;
            }
        };
    }

    private record Face(Mesh.Quad quad, Plane first, Plane second) {
        boolean visibleFrom(Vec3 eye) {
            return first.visibleFrom(eye) || second.visibleFrom(eye);
        }
    }

    // Follow the index buffer's winding. Curved lighting normals do not describe the face plane.
    private record Plane(double nx, double ny, double nz, double offset) {
        static Plane triangle(Mesh.Quad q, int b, int c) {
            Vec3 origin = corner(q, 0);
            Vec3 normal = corner(q, b).subtract(origin).cross(corner(q, c).subtract(origin));
            // Keep grazing faces. A zero-area triangle has no fragments from either side.
            double offset = -normal.dot(origin) + EYE_MARGIN * normal.length();
            return new Plane(normal.x, normal.y, normal.z, offset);
        }

        private static Vec3 corner(Mesh.Quad q, int i) {
            return new Vec3(q.x[i], q.y[i], q.z[i]);
        }

        boolean visibleFrom(Vec3 eye) {
            return nx * eye.x + ny * eye.y + nz * eye.z + offset > 0;
        }
    }
}
