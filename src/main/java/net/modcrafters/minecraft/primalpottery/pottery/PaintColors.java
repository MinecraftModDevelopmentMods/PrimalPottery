package net.modcrafters.minecraft.primalpottery.pottery;

import net.minecraft.world.item.DyeColor;

public final class PaintColors {
    private PaintColors() {}

    public static int rgb(int color) {
        if (color >= FacePaint.COLORS) {
            return FacePaint.flowerRgb(color);
        }
        //? if >=1.21 {
        return DyeColor.byId(color).getTextureDiffuseColor() & 0xFFFFFF;
        //?} else {
        /*float[] rgb = DyeColor.byId(color).getTextureDiffuseColors();
        return Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
        *///?}
    }
}
