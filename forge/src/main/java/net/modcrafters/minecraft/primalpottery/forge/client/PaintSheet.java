package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.client.textures.ForgeTextureMetadata;
import net.minecraftforge.client.textures.ITextureAtlasSpriteLoader;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.PaintSheetTiles;

/** Stable tiles in the ordinary block atlas. Compiled chunks can keep their UVs until the next resource reload. */
final class PaintSheet extends TextureAtlasSprite {
    private static final int SIDE = FacePaint.SIDE;
    final PaintSheetTiles tiles = new PaintSheetTiles();
    private final int mipLevels;

    private PaintSheet(ResourceLocation atlas, SpriteContents contents, int width, int height, int x, int y, int mipLevels) {
        super(atlas, contents, width, height, x, y);
        this.mipLevels = mipLevels;
    }

    boolean supportsTiles() {
        return contents().width() == PaintSheetTiles.SIZE && contents().height() == PaintSheetTiles.SIZE
                && (SIDE >> mipLevels) > 0;
    }

    @Override public Ticker createTicker() {
        // Minecraft binds the correct atlas before ticking its sprites and replaces the ticker on reload.
        return new Ticker() {
            @Override public void tickAndUpload() {
                for (PaintSheetTiles.Upload next = tiles.poll(); next != null; next = tiles.poll()) upload(next);
            }

            @Override public void close() {}
        };
    }

    private void upload(PaintSheetTiles.Upload slot) {
        NativeImage pixels = new NativeImage(SIDE, SIDE, true);
        NativeImage[] levels = {pixels};
        try {
            for (int i = 0; i < slot.pixels.length; i++) {
                pixels.setPixelRGBA(i % SIDE, i / SIDE, slot.pixels[i]);
            }
            levels = MipmapGenerator.generateMipLevels(levels, mipLevels);
            for (int i = 0; i < levels.length; i++) {
                NativeImage level = levels[i];
                level.upload(i, (getX() + slot.x) >> i, (getY() + slot.y) >> i,
                        0, 0, level.getWidth(), level.getHeight(), mipLevels > 0, false);
            }
        } finally {
            for (NativeImage level : levels) level.close();
        }
    }

    static final class Loader implements ITextureAtlasSpriteLoader {
        @Override public SpriteContents loadContents(ResourceLocation name, Resource resource, FrameSize size, NativeImage image,
                AnimationMetadataSection animation, ForgeTextureMetadata metadata) {
            return new SpriteContents(name, size, image, animation, metadata);
        }

        @Override public TextureAtlasSprite makeSprite(ResourceLocation atlas, SpriteContents contents, int width, int height,
                int x, int y, int mipLevels) {
            return new PaintSheet(atlas, contents, width, height, x, y, mipLevels);
        }
    }
}
