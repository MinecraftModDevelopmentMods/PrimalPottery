package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

public final class RawPotteryItem extends Item {
    @Override public String getItemStackDisplayName(ItemStack stack) { return PotteryNames.display(stack, true); }
    @Override public int getItemStackLimit(ItemStack stack) {
        return PaintedPotEntity.fromStack(stack).size().emptyStackLimit;
    }

    @Override public void addInformation(ItemStack stack, World level, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.translateToLocal("tooltip.primalpottery.needs_firing"));
        if (!PaintingRegistration.dyed(stack)) {
            lines.add(TextFormatting.GRAY + I18n.translateToLocal("tooltip.primalpottery.can_be_dyed"));
        }
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        if (capacity > 0) lines.add(TextFormatting.DARK_GRAY + I18n.translateToLocalFormatted("tooltip.primalpottery.will_contain", capacity));
    }
}
