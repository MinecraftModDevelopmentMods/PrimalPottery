package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.item.ItemStack;

/** Called after vanilla's smelting lookup, and by the machines of some other mods. Only the raw-pottery recipe has an input-dependent result. */
public final class FirePotteryRecipe {
    private FirePotteryRecipe() {}

    public static boolean canCombine(ItemStack output, ItemStack result) {
        boolean pottery = result.getItem() instanceof RawPotteryItem || result.getItem() == net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT);
        return output.isItemEqual(result) && (!pottery || ItemStack.areItemStackTagsEqual(output, result));
    }

    /** For mods that look a recipe up by the exact item, tags included. */
    public static ItemStack withoutProfile(ItemStack stack) {
        return stack.getItem() instanceof RawPotteryItem && stack.hasTagCompound()
                ? new ItemStack(stack.getItem(), stack.getCount(), stack.getMetadata()) : stack;
    }

    public static ItemStack preserveProfile(ItemStack result, ItemStack input) {
        if (input.isEmpty() || !(input.getItem() instanceof RawPotteryItem) || result.isEmpty()
                || result.getItem() != net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT)) return result;
        ItemStack fired = result.copy();
        if (input.hasTagCompound()) fired.setTagCompound(input.getTagCompound().copy());
        return fired;
    }
}
