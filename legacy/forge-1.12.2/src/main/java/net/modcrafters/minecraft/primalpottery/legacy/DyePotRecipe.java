package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class DyePotRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    @Override public boolean canFit(int width, int height) { return width == height && (width == 2 || width == 3); }
    @Override public boolean matches(InventoryCrafting grid, World level) { return !result(grid).isEmpty(); }
    @Override public ItemStack getRecipeOutput() { return ItemStack.EMPTY; }
    @Override public boolean isDynamic() { return true; }
    @Override public ItemStack getCraftingResult(InventoryCrafting grid) { return result(grid); }

    private ItemStack result(InventoryCrafting grid) {
        ItemStack raw = ItemStack.EMPTY;
        int color = -1;
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() == PrimalPotteryForge.RAW && raw.isEmpty() && !PaintingRegistration.dyed(stack)) raw = stack;
            else if (color == -1 && PaintingRegistration.color(stack) >= 0) color = PaintingRegistration.color(stack);
            else return ItemStack.EMPTY;
        }
        if (raw.isEmpty() || color < 0) return ItemStack.EMPTY;
        ItemStack result = raw.copy();
        result.setCount(1);
        if (!result.hasTagCompound()) result.setTagCompound(new NBTTagCompound());
        result.getTagCompound().setString("dye", Pigments.NAMES[color]);
        return result;
    }
}
