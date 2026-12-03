package net.modcrafters.minecraft.primalpottery.forge.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraftforge.client.model.lighting.QuadLighter;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.PaintSheetTiles;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.PaintTile;
import net.modcrafters.minecraft.primalpottery.pottery.VesselQuadPacker;

final class PotteryQuads extends VesselQuadPacker<BakedQuad, TextureAtlasSprite> {
    private final PaintSheet sheet;
    private final int[] palette;
    private final boolean inventoryModel;

    PotteryQuads(TextureAtlasSprite clay, TextureAtlasSprite inks, TextureAtlasSprite sheet, TextureAtlasSprite dyed,
                 boolean inventoryModel) {
        super(clay, inks, dyed, 8);
        this.inventoryModel = inventoryModel;
        // A resource pack can animate the ink palette. Its original sprite keeps that animation live.
        boolean staticPalette = inks.contents().getUniqueFrames().limit(2).count() == 1;
        this.sheet = staticPalette && sheet instanceof PaintSheet custom && custom.supportsTiles() ? custom : null;
        this.palette = PaintSheetTiles.palette(inks.contents().width(), inks.contents().height(),
                (x, y) -> inks.getPixelRGBA(0, x, y));
    }

    @Override protected PaintTile paintTile(FacePaint paint) {
        return sheet == null ? null : sheet.tiles.reserve(paint, palette);
    }

    @Override protected TextureAtlasSprite paintSheet() { return sheet; }

    @Override protected float u(TextureAtlasSprite sprite, float pixels) { return sprite.getU(pixels); }
    @Override protected float v(TextureAtlasSprite sprite, float pixels) { return sprite.getV(pixels); }

    @Override protected BakedQuad quad(int[] vertices, TextureAtlasSprite sprite, float nx, float ny, float nz) {
        Direction face = Direction.getNearest(nx, ny, nz);
        if (inventoryModel) return new BakedQuad(vertices, -1, face, sprite, true);

        shadeWall(vertices, nx, ny, nz, (x, y, z) -> QuadLighter.calculateShade(x, y, z, false));
        return new BakedQuad(vertices, -1, face, sprite, false, false);
    }
}
