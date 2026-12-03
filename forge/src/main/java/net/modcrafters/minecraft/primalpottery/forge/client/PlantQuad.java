package net.modcrafters.minecraft.primalpottery.forge.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.client.model.IQuadTransformer;

/** A miniature block samples light where it grows, even above the planter's block. */
final class PlantQuad extends BakedQuad {
    private final BlockPos cell;

    PlantQuad(int[] vertices, BakedQuad source, BlockPos cell) {
        super(vertices, -1, source.getDirection(), source.getSprite(), source.isShade(), false);
        this.cell = cell;
    }

    BakedQuad lit(BlockAndTintGetter level, BlockPos origin) {
        BlockPos pos = origin.offset(cell);
        int block = level.getBrightness(LightLayer.BLOCK, pos);
        int sky = level.getBrightness(LightLayer.SKY, pos);
        // Keep the cached mesh independent of the world. Forge combines UV2 with its
        // ordinary face light, which can come from the opaque support below a large pot.
        int[] data = getVertices().clone();
        for (int i = IQuadTransformer.UV2; i < data.length; i += IQuadTransformer.STRIDE) {
            data[i] = LightTexture.pack(Math.max(block, LightTexture.block(data[i])), Math.max(sky, LightTexture.sky(data[i])));
        }
        return new BakedQuad(data, -1, getDirection(), getSprite(), isShade(), false);
    }
}
