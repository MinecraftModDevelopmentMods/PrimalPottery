package net.modcrafters.minecraft.primalpottery.forge.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransform;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Measure the projected silhouette once per baked mesh, including lids and plants. */
final class InventoryPotteryTransform {
    private static final float USABLE_SIZE = 14f / 16f;
    private record Fit(float x, float y, float scale) {}

    private final Matrix4f camera;
    // Weak keys compare by identity and release entries when the bakery evicts a mesh.
    private final Map<List<BakedQuad>, Fit> fits = new MapMaker().weakKeys().makeMap();

    InventoryPotteryTransform(ItemTransform transform) {
        PoseStack pose = new PoseStack();
        transform.apply(false, pose);
        pose.translate(-.5f, -.5f, -.5f);
        camera = pose.last().pose();
    }

    void apply(PoseStack pose, List<BakedQuad> mesh) {
        if (mesh.isEmpty()) return;
        Fit fit = fits.computeIfAbsent(mesh, this::measure);
        pose.translate(fit.x(), fit.y(), 0);
        pose.scale(fit.scale(), fit.scale(), fit.scale());
    }

    private Fit measure(List<BakedQuad> mesh) {
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        Vector3f vertex = new Vector3f();
        for (BakedQuad quad : mesh) {
            int[] data = quad.getVertices();
            for (int i = 0; i < data.length; i += data.length / 4) {
                vertex.set(Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]), Float.intBitsToFloat(data[i + 2]));
                camera.transformPosition(vertex);
                min.min(vertex);
                max.max(vertex);
            }
        }
        float extent = Math.max(max.x - min.x, max.y - min.y);
        float scale = extent > USABLE_SIZE ? USABLE_SIZE / extent : 1;
        return new Fit(-(min.x + max.x) * scale / 2, -(min.y + max.y) * scale / 2, scale);
    }
}
