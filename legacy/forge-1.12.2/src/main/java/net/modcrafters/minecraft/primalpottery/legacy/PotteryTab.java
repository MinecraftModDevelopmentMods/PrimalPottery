package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.modcrafters.minecraft.primalpottery.legacy.dining.DiningRegistration;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;

final class PotteryTab extends CreativeTabs {
    PotteryTab() { super("primalpottery"); }
    @Override public ItemStack getTabIconItem() { return new ItemStack(PrimalPotteryForge.WHEEL); }
    @Override public void displayAllRelevantItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(PrimalPotteryForge.WHEEL));
        items.add(new ItemStack(PaintingRegistration.TABLE));
        items.add(new ItemStack(DiningRegistration.cutlery()));
        items.add(new ItemStack(PrimalPotteryForge.template(TemplateKind.SMALL_RAW)));
        items.add(new ItemStack(PrimalPotteryForge.template(TemplateKind.LARGE_RAW)));
    }
}
