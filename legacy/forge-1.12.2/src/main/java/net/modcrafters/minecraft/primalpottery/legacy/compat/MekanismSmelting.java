package net.modcrafters.minecraft.primalpottery.legacy.compat;

import mekanism.common.recipe.RecipeHandler;
import mekanism.common.recipe.inputs.MachineInput;
import mekanism.common.recipe.machines.SmeltingRecipe;
import mekanism.common.recipe.outputs.ItemStackOutput;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.modcrafters.minecraft.primalpottery.legacy.FirePotteryRecipe;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.legacy.RawPotteryItem;

/** Mekanism copies furnace recipes with a fixed result, and compares the input's tag, so it refuses a shaped pot.
 * Only load this class when Mekanism is installed. */
public final class MekanismSmelting extends SmeltingRecipe {
    private MekanismSmelting() { super(new ItemStack(PrimalPotteryForge.RAW), new ItemStack(PrimalPotteryForge.POT)); }

    /** Call after Mekanism has copied the furnace recipes, so this replaces its copy of ours. */
    public static void register() {
        MachineInput.addCustomItemMatcher(RawPotteryItem.class, (definition, stack) -> definition.getItem() == stack.getItem());
        RecipeHandler.Recipe.ENERGIZED_SMELTER.put(new MekanismSmelting());
    }

    @Override public boolean canOperate(NonNullList<ItemStack> inventory, int input, int output) {
        return inputMatches(inventory, input) && fired(inventory.get(input)).applyOutputs(inventory, output, false);
    }

    @Override public void operate(NonNullList<ItemStack> inventory, int input, int output) {
        ItemStackOutput fired = fired(inventory.get(input));
        if (getInput().useItemStackFromInventory(inventory, input, true)) fired.applyOutputs(inventory, output, true);
    }

    private ItemStackOutput fired(ItemStack raw) { return new ItemStackOutput(FirePotteryRecipe.preserveProfile(getOutput().output, raw)); }

    @Override public SmeltingRecipe copy() { return new MekanismSmelting(); }
}
