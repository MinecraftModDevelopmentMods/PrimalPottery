package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.item.ItemStack;

/** Called after vanilla's smelting lookup. Only the raw-pottery recipe has an input-dependent result. */
public final class FirePotteryRecipe {
    private FirePotteryRecipe() {}

    public static boolean canCombine(ItemStack output, ItemStack result) {
        return output.isItemEqual(result) && (result.getItem() != net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT)
                || ItemStack.areItemStackTagsEqual(output, result));
    }

    public static ItemStack preserveProfile(ItemStack result, ItemStack input) {
        if (input.isEmpty() || !(input.getItem() instanceof RawPotteryItem) || result.isEmpty()
                || result.getItem() != net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT)) return result;
        ItemStack fired = result.copy();
        if (input.hasTagCompound()) fired.setTagCompound(input.getTagCompound().copy());
        return fired;
    }
}
