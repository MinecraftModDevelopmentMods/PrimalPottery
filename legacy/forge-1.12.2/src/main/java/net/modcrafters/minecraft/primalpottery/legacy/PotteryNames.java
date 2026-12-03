package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

final class PotteryNames {
    private PotteryNames() {}

    private static final TextFormatting[] DYE_TEXT = {
            TextFormatting.WHITE, TextFormatting.GOLD, TextFormatting.LIGHT_PURPLE, TextFormatting.AQUA,
            TextFormatting.YELLOW, TextFormatting.GREEN, TextFormatting.LIGHT_PURPLE, TextFormatting.DARK_GRAY,
            TextFormatting.GRAY, TextFormatting.DARK_AQUA, TextFormatting.DARK_PURPLE, TextFormatting.BLUE,
            TextFormatting.GOLD, TextFormatting.DARK_GREEN, TextFormatting.RED, TextFormatting.BLACK
    };

    static String display(ItemStack stack, boolean raw) {
        String shape = I18n.translateToLocal(PaintedPotEntity.fromStack(stack).classify().type().shapeKey());
        String name = raw ? I18n.translateToLocalFormatted("item.primalpottery.raw_shape", shape) : shape;
        if (stack.hasTagCompound()) {
            String dye = stack.getTagCompound().getString("dye");
            for (int i = 0; i < Pigments.NAMES.length; i++) {
                if (Pigments.NAMES[i].equals(dye)) return DYE_TEXT[i] + name + TextFormatting.RESET;
            }
        }
        return name;
    }
}
