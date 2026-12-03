package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotBlock.PlantLight;

/** Keep world light out of cached plant geometry and inventory models. */
final class PlantQuad extends BakedQuad {
    private final BlockPos cell;

    PlantQuad(int[] vertices, BakedQuad source, BlockPos cell) {
        super(vertices, -1, source.getFace(), source.getSprite(), source.shouldApplyDiffuseLighting(), source.getFormat());
        this.cell = cell;
    }

    static List<BakedQuad> lit(List<BakedQuad> mesh, PlantLight light) {
        List<BakedQuad> result = new ArrayList<>(mesh.size());
        for (BakedQuad quad : mesh) {
            result.add(quad instanceof PlantQuad ? ((PlantQuad) quad).lit(light) : quad);
        }
        return result;
    }

    private BakedQuad lit(PlantLight light) {
        // In 1.12 the seventh word holds a normal for ITEM and lightmap UVs for BLOCK.
        // Forge reconstructs the face normal for BLOCK when it pipes the quad.
        boolean block = getFormat().equals(DefaultVertexFormats.BLOCK);
        if (!block && !getFormat().equals(DefaultVertexFormats.ITEM)) return this;
        int[] data = getVertexData().clone();
        int packed = light.at(cell);
        for (int i = 6; i < data.length; i += 7) {
            int old = block ? data[i] : 0;
            data[i] = Math.max(old & 0xffff, packed & 0xffff) | Math.max(old >>> 16, packed >>> 16) << 16;
        }
        return new BakedQuad(data, -1, getFace(), getSprite(), shouldApplyDiffuseLighting(), DefaultVertexFormats.BLOCK);
    }
}
