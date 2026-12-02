package net.modcrafters.minecraft.primalpottery.forge.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.PaintTile;
import net.modcrafters.minecraft.primalpottery.pottery.VesselQuadPacker;

final class PotteryQuads extends VesselQuadPacker<BakedQuad, TextureAtlasSprite> {
    private final PaintSheet sheet;
    private final TextureAtlasSprite palette;

    PotteryQuads(TextureAtlasSprite clay, TextureAtlasSprite inks, TextureAtlasSprite sheet) {
        super(clay, inks, 8);
        // A resource pack can animate the ink palette. Its original sprite keeps that animation live.
        boolean staticPalette = inks.contents().getUniqueFrames().limit(2).count() == 1;
        this.sheet = staticPalette && sheet instanceof PaintSheet custom ? custom : null;
        this.palette = inks;
    }

    @Override protected PaintTile paintTile(FacePaint paint) {
        return sheet == null ? null : sheet.reserve(paint, palette);
    }

    @Override protected TextureAtlasSprite paintSheet() { return sheet; }

    @Override protected float u(TextureAtlasSprite sprite, float pixels) { return sprite.getU(pixels); }
    @Override protected float v(TextureAtlasSprite sprite, float pixels) { return sprite.getV(pixels); }

    @Override protected BakedQuad quad(int[] vertices, TextureAtlasSprite sprite, float nx, float ny, float nz) {
        return new BakedQuad(vertices, -1, Direction.getNearest(nx, ny, nz), sprite, true);
    }
}
