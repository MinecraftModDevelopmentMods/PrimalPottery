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

        // Axis-based block lighting flips abruptly between neighboring rings of a curved wall.
        // Bake the directional component only. Minecraft still supplies the local sky and block light.
        float shade = wallShade(nx, ny, nz);
        for (int i = 3; i < vertices.length; i += 8) {
            int color = vertices[i];
            int r = Math.round((color & 255) * shade);
            int g = Math.round((color >>> 8 & 255) * shade);
            int b = Math.round((color >>> 16 & 255) * shade);
            vertices[i] = (color & 0xff000000) | b << 16 | g << 8 | r;
        }
        return new BakedQuad(vertices, -1, face, sprite, false, false);
    }

    private static float wallShade(float nx, float ny, float nz) {
        float radial = (float) Math.hypot(nx, nz);
        if (radial == 0) return ny < 0 ? .5f : 1f;
        // Match the restrained fired-clay tilt in the modern pottery renderer.
        float slope = Math.max(-.99f, Math.min(.99f, ny / radial)) * .30f;
        float length = (float) Math.sqrt(1 + slope * slope);
        return QuadLighter.calculateShade(nx / radial / length, slope / length, nz / radial / length, false);
    }
}
