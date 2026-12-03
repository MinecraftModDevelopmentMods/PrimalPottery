package net.modcrafters.minecraft.primalpottery.legacy.client;

import com.google.common.collect.MapMaker;
import java.util.List;
import java.util.Map;
import javax.vecmath.Matrix4f;
import javax.vecmath.Point3f;
import net.minecraft.client.renderer.block.model.BakedQuad;

/** Centers the visible mesh inside a 16-pixel slot with a one-pixel margin. */
final class InventoryPotteryTransform {
    private static final float USABLE_WIDTH = 14f / 16f;
    private final Matrix4f camera = new Matrix4f();
    // Weak keys compare baked lists by identity and let evicted pottery meshes be collected.
    private final Map<List<BakedQuad>, Matrix4f> fitted = new MapMaker().weakKeys().makeMap();

    InventoryPotteryTransform(Matrix4f camera) {
        this.camera.setIdentity();
        if (camera != null) this.camera.set(camera);
    }

    Matrix4f forMesh(List<BakedQuad> mesh) {
        return fitted.computeIfAbsent(mesh, this::fit);
    }

    private Matrix4f fit(List<BakedQuad> mesh) {
        if (mesh.isEmpty()) return camera;
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        Point3f point = new Point3f();
        for (BakedQuad quad : mesh) {
            int[] vertices = quad.getVertexData();
            int stride = quad.getFormat().getIntegerSize();
            for (int i = 0; i < vertices.length; i += stride) {
                // RenderItem subtracts the block center before applying the GUI camera.
                point.set(Float.intBitsToFloat(vertices[i]) - .5f,
                        Float.intBitsToFloat(vertices[i + 1]) - .5f,
                        Float.intBitsToFloat(vertices[i + 2]) - .5f);
                camera.transform(point);
                minX = Math.min(minX, point.x);
                maxX = Math.max(maxX, point.x);
                minY = Math.min(minY, point.y);
                maxY = Math.max(maxY, point.y);
            }
        }
        float extent = Math.max(maxX - minX, maxY - minY);
        float scale = extent > USABLE_WIDTH ? USABLE_WIDTH / extent : 1f;
        Matrix4f fit = new Matrix4f();
        fit.set(scale);
        fit.m03 = -scale * (minX + maxX) / 2;
        fit.m13 = -scale * (minY + maxY) / 2;
        fit.mul(camera);
        return fit;
    }
}
