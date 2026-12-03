package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.PaintSheetTiles;

/** Forge 1.12 ticks animated sprites with the block atlas bound. Each reserved tile uploads once. */
final class PaintSheet extends TextureAtlasSprite {
    final PaintSheetTiles tiles = new PaintSheetTiles();

    PaintSheet(String name) { super(name); }

    boolean supportsTiles() {
        return getIconWidth() == PaintSheetTiles.SIZE && getIconHeight() == PaintSheetTiles.SIZE
                && getFrameCount() == 1 && getFrameTextureData(0).length <= 5;
    }

    @Override public boolean hasAnimationMetadata() { return true; }

    @Override public void updateAnimation() {
        for (PaintSheetTiles.Upload next = tiles.poll(); next != null; next = tiles.poll()) {
            int side = FacePaint.SIDE;
            int levels = getFrameTextureData(0).length;
            int[][] data = new int[levels][];
            data[0] = next.pixels;
            int[][] mips = TextureUtil.generateMipmapData(levels - 1, side, data);
            TextureUtil.uploadTextureMipmap(mips, side, side, getOriginX() + next.x, getOriginY() + next.y, false, false);
        }
    }
}
