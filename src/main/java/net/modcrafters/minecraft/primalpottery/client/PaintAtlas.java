package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.PaintColors;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.modcrafters.minecraft.primalpottery.Ids;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

/** Render-thread texture pages for the designs on loaded pots. A queued draw keeps its tile alive. */
public final class PaintAtlas {
    static final int SIZE = 256;
    private static final int PITCH = FacePaint.SIDE + 2;
    private static final int ACROSS = SIZE / PITCH;
    private static final List<Page> pages = new ArrayList<>();
    private static final WeakHashMap<FacePaint, TileRef> patterns = new WeakHashMap<>();
    private static ReferenceQueue<Tile> unused = new ReferenceQueue<>();

    // Items and editor previews are transient. Keep recent designs warm between frames.
    private static final LinkedHashMap<FacePaint, Tile> displayed = new LinkedHashMap<>(64, 0.75F, true);

    static Tile forDisplay(FacePaint pattern) {
        Tile tile = displayed.computeIfAbsent(pattern, PaintAtlas::acquire);
        if (displayed.size() > 128) displayed.pollFirstEntry();
        return tile;
    }

    record Tile(FacePaint pattern, Page page, int x, int y) {}

    private static final class TileRef extends WeakReference<Tile> {
        final int slot;
        final Page page;

        TileRef(Tile tile, int slot) {
            super(tile, unused);
            this.slot = slot;
            this.page = tile.page();
        }
    }

    static final class Page {
        final int index;
        final Identifier texture;
        final DynamicTexture image;
        final TileRef[] slots = new TileRef[ACROSS * ACROSS];
        int count;
        boolean dirty;

        Page(int index) {
            this.index = index;
            texture = pageTexture(index);
            //? if >=26.1 {
            image = new DynamicTexture(texture::toString, SIZE, SIZE, true);
            //?} else
            //image = new DynamicTexture(SIZE, SIZE, true);
            Minecraft.getInstance().getTextureManager().register(texture, image);
        }

        void upload() {
            if (dirty) {
                image.upload();
                dirty = false;
            }
        }
    }

    private PaintAtlas() {}

    public static Identifier pageTexture(int index) {
        return Ids.of("dynamic/pottery_paint_" + index);
    }

    public static void clear() {
        for (Page page : pages) {
            if (page != null) Minecraft.getInstance().getTextureManager().release(page.texture);
        }
        pages.clear();
        patterns.clear();
        displayed.clear();
        unused = new ReferenceQueue<>();
    }

    static Tile acquire(FacePaint paint) {
        for (TileRef expired; (expired = (TileRef) unused.poll()) != null;) {
            Page page = expired.page;
            page.slots[expired.slot] = null;
            if (--page.count == 0) {
                Minecraft.getInstance().getTextureManager().release(page.texture);
                pages.set(page.index, null);
            }
        }
        TileRef ref = patterns.get(paint);
        Tile tile = ref == null ? null : ref.get();
        if (tile != null) return tile;

        Page page = null;
        for (Page candidate : pages) {
            if (candidate != null && candidate.count < candidate.slots.length) {
                page = candidate;
                break;
            }
        }
        if (page == null) {
            int hole = pages.indexOf(null);
            page = new Page(hole < 0 ? pages.size() : hole);
            if (hole < 0) pages.add(page);
            else pages.set(hole, page);
        }
        int slot = 0;
        while (page.slots[slot] != null) slot++;
        int x = slot % ACROSS * PITCH + 1, y = slot / ACROSS * PITCH + 1;
        var pixels = page.image.getPixels();
        for (int v = -1; v <= FacePaint.SIDE; v++) {
            for (int u = -1; u <= FacePaint.SIDE; u++) {
                int ink = paint.color(Math.clamp(v, 0, FacePaint.SIDE-1) * FacePaint.SIDE + Math.clamp(u, 0, FacePaint.SIDE-1));
                int argb = ink < 0 ? 0 : 0xFF000000 | PaintColors.rgb(ink);
                //? if >=26.1 {
                pixels.setPixel(x+u, y+v, argb);
                //?} else
                //pixels.setPixelRGBA(x+u, y+v, (argb & 0xFF00FF00) | ((argb >> 16) & 255) | ((argb & 255) << 16));
            }
        }
        page.dirty = true;
        tile = new Tile(paint, page, x, y);
        page.slots[slot] = new TileRef(tile, slot);
        page.count++;
        patterns.put(paint, page.slots[slot]);
        return tile;
    }
}
