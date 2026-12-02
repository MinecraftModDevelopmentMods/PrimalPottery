package net.modcrafters.minecraft.primalpottery.forge.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.modcrafters.minecraft.primalpottery.pottery.VesselQuadPacker;

final class PotteryQuads extends VesselQuadPacker<BakedQuad, TextureAtlasSprite> {
    PotteryQuads(TextureAtlasSprite clay, TextureAtlasSprite inks) {
        super(clay, inks, 8);
    }

    @Override protected float u(TextureAtlasSprite sprite, float pixels) { return sprite.getU(pixels); }
    @Override protected float v(TextureAtlasSprite sprite, float pixels) { return sprite.getV(pixels); }

    @Override protected BakedQuad quad(int[] vertices, TextureAtlasSprite sprite, float nx, float ny, float nz) {
        return new BakedQuad(vertices, -1, Direction.getNearest(nx, ny, nz), sprite, true);
    }
}
