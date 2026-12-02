package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.modcrafters.minecraft.primalpottery.pottery.VesselQuadPacker;

final class PotteryQuads extends VesselQuadPacker<BakedQuad, TextureAtlasSprite> {
    PotteryQuads(TextureAtlasSprite clay, TextureAtlasSprite inks) {
        super(clay, inks, DefaultVertexFormats.ITEM.getIntegerSize());
    }

    @Override protected float u(TextureAtlasSprite sprite, float pixels) { return sprite.getInterpolatedU(pixels); }
    @Override protected float v(TextureAtlasSprite sprite, float pixels) { return sprite.getInterpolatedV(pixels); }

    @Override protected BakedQuad quad(int[] vertices, TextureAtlasSprite sprite, float nx, float ny, float nz) {
        return new BakedQuad(vertices, -1, EnumFacing.getFacingFromVector(nx, ny, nz), sprite, true, DefaultVertexFormats.ITEM);
    }
}
