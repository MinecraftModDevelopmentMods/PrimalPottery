package net.modcrafters.minecraft.primalpottery.forge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

final class RawPotteryItem extends Item {
    RawPotteryItem() { super(new Properties()); }
    @Override public Component getName(ItemStack stack) { return PotteryNames.display(stack, true); }
    @Override public int getMaxStackSize(ItemStack stack) {
        return PaintedPotEntity.fromStack(stack).size().emptyStackLimit;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.primalpottery.needs_firing").withStyle(ChatFormatting.GRAY));
        if (!PaintingRegistration.dyed(stack)) {
            lines.add(Component.translatable("tooltip.primalpottery.can_be_dyed").withStyle(ChatFormatting.GRAY));
        }
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        if (capacity > 0) lines.add(Component.translatable("tooltip.primalpottery.will_contain", capacity).withStyle(ChatFormatting.DARK_GRAY));
    }
}
