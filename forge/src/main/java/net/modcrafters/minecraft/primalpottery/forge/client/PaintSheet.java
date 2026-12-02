package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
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
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel.PaintTile;

/** Stable tiles in the ordinary block atlas. Compiled chunks can keep their UVs until the next resource reload. */
final class PaintSheet extends TextureAtlasSprite {
    private static final int SIDE = FacePaint.SIDE;
    private static final int SHEET_SIZE = 256;
    private static final int COLUMNS = SHEET_SIZE / SIDE;
    private final Map<FacePaint, PaintTile> tiles = new HashMap<>();
    private final ArrayDeque<Upload> pending = new ArrayDeque<>();
    private final int mipLevels;

    private record Upload(FacePaint paint, int x, int y, TextureAtlasSprite palette) {}

    private PaintSheet(ResourceLocation atlas, SpriteContents contents, int width, int height, int x, int y, int mipLevels) {
        super(atlas, contents, width, height, x, y);
        this.mipLevels = mipLevels;
    }

    /** Chunk workers reserve tiles. Once full, new designs use the existing palette geometry. */
    synchronized PaintTile reserve(FacePaint paint, TextureAtlasSprite palette) {
        if (FacePaint.EMPTY.equals(paint)) return null;
        PaintTile cached = tiles.get(paint);
        if (cached != null) return cached;
        if (tiles.size() == COLUMNS * COLUMNS || contents().width() != SHEET_SIZE || contents().height() != SHEET_SIZE
                || (SIDE >> mipLevels) == 0) return null;
        int x = tiles.size() % COLUMNS;
        int y = tiles.size() / COLUMNS;
        double span = 16.0 / COLUMNS;
        PaintTile tile = new PaintTile(x * span, y * span, span);
        tiles.put(paint, tile);
        pending.add(new Upload(paint, x * SIDE, y * SIDE, palette));
        return tile;
    }

    private synchronized Upload nextUpload() { return pending.poll(); }

    @Override public Ticker createTicker() {
        // Minecraft binds the correct atlas before ticking its sprites and replaces the ticker on reload.
        return new Ticker() {
            @Override public void tickAndUpload() {
                for (Upload next = nextUpload(); next != null; next = nextUpload()) upload(next);
            }

            @Override public void close() {}
        };
    }

    private void upload(Upload slot) {
        NativeImage pixels = new NativeImage(SIDE, SIDE, true);
        NativeImage[] levels = {pixels};
        try {
            TextureAtlasSprite palette = slot.palette();
            for (int i = 0; i < FacePaint.CELLS; i++) {
                int ink = slot.paint().color(i);
                if (ink == FacePaint.ERASE) continue;
                int x = (2 * (ink % 8) + 1) * palette.contents().width() / 16;
                int y = (2 * (ink / 8) + 1) * palette.contents().height() / 8;
                pixels.setPixelRGBA(i % SIDE, i / SIDE, palette.getPixelRGBA(0, x, y));
            }
            levels = MipmapGenerator.generateMipLevels(levels, mipLevels);
            for (int i = 0; i < levels.length; i++) {
                NativeImage level = levels[i];
                level.upload(i, (getX() + slot.x()) >> i, (getY() + slot.y()) >> i,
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
