package net.modcrafters.minecraft.primalpottery.painting;

import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

/** Vanilla dyes in wool-colour order on both Forge versions. */
public final class Pigments {
    public static final String[] NAMES = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    private static final int[] GLAZE = {0xffffff,0xff5500,0xff2bd6,0x2ecfff,0xffea00,0x7dff1a,0xff5c9d,0x5a5a5a,
            0xc6c6c6,0x00e5e5,0xc43bff,0x2f4bff,0xc46a28,0x3dcc12,0xff2a2a,0x1a1a1a};
    private static final int[] INK = {0xf9fffe,0xf9801d,0xc74ebd,0x3ab3da,0xfed83d,0x80c71f,0xf38baa,0x474f52,
            0x9d9d97,0x169c9c,0x8932b8,0x3c44aa,0x835432,0x5e7c16,0xb02e26,0x1d1d21};
    public static int clayTint(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return GLAZE[i];
        return -1;
    }
    public static int ink(int color) { return color < 16 ? INK[color] : FacePaint.flowerRgb(color); }
    private Pigments() {}
}
