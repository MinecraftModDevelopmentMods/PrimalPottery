package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class DyePotRecipe extends CustomRecipe {
    DyePotRecipe(ResourceLocation id, CraftingBookCategory category) { super(id, category); }
    @Override public RecipeSerializer<?> getSerializer() { return PaintingRegistration.DYE_RECIPE.get(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width == height && (width == 2 || width == 3); }
    @Override public boolean matches(CraftingContainer grid, Level level) { return !result(grid).isEmpty(); }
    @Override public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) { return result(grid); }

    private ItemStack result(CraftingContainer grid) {
        ItemStack raw = ItemStack.EMPTY;
        int color = -1;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() == PrimalPotteryForge.RAW.get() && raw.isEmpty() && !PaintingRegistration.dyed(stack)) raw = stack;
            else if (color == -1 && PaintingRegistration.color(stack) >= 0) color = PaintingRegistration.color(stack);
            else return ItemStack.EMPTY;
        }
        if (raw.isEmpty() || color < 0) return ItemStack.EMPTY;
        ItemStack result = raw.copy();
        result.setCount(1);
        result.getOrCreateTag().putString("dye", Pigments.NAMES[color]);
        return result;
    }
}
