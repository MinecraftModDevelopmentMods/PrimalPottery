package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.PaintSheetTiles;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.PaintTile;
import net.modcrafters.minecraft.primalpottery.pottery.VesselQuadPacker;

final class PotteryQuads extends VesselQuadPacker<BakedQuad, TextureAtlasSprite> {
    private final PaintSheet sheet;
    private final int[] palette;

    PotteryQuads(TextureAtlasSprite clay, TextureAtlasSprite inks, TextureAtlasSprite atlasSprite, TextureAtlasSprite dyed) {
        super(clay, inks, dyed, DefaultVertexFormats.ITEM.getIntegerSize());
        PaintSheet candidate = atlasSprite instanceof PaintSheet ? (PaintSheet) atlasSprite : null;
        sheet = candidate != null && candidate.supportsTiles() && !inks.hasAnimationMetadata() ? candidate : null;
        palette = sheet == null ? null : PaintSheetTiles.palette(inks.getIconWidth(), inks.getIconHeight(),
                (x, y) -> inks.getFrameTextureData(0)[0][y * inks.getIconWidth() + x]);
    }

    @Override protected PaintTile paintTile(FacePaint paint) {
        return sheet == null ? null : sheet.tiles.reserve(paint, palette);
    }

    @Override protected TextureAtlasSprite paintSheet() { return sheet; }

    @Override protected float u(TextureAtlasSprite sprite, float pixels) { return sprite.getInterpolatedU(pixels); }
    @Override protected float v(TextureAtlasSprite sprite, float pixels) { return sprite.getInterpolatedV(pixels); }

    @Override protected BakedQuad quad(int[] vertices, TextureAtlasSprite sprite, float nx, float ny, float nz) {
        return new BakedQuad(vertices, -1, EnumFacing.getFacingFromVector(nx, ny, nz), sprite, true, DefaultVertexFormats.ITEM);
    }
}
