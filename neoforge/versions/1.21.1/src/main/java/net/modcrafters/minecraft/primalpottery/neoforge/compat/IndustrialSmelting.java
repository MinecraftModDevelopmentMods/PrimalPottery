package net.modcrafters.minecraft.primalpottery.neoforge.compat;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;

/** Only load this class when Modern Industrialization is installed. */
public final class IndustrialSmelting {
    private IndustrialSmelting() {}

    public static boolean firesPottery(MachineRecipe recipe) {
        return recipe.itemOutputs.size() == 1 && recipe.itemOutputs.getFirst().variant().isOf(ModItems.POTTERY);
    }

    /** What the first raw pot in these slots fires into. The machines take that one first. */
    public static ItemStack fireFirst(List<ConfigurableItemStack> inputs) {
        for (ConfigurableItemStack slot : inputs) {
            ItemStack input = slot.toStack();
            if (input.is(ModItems.RAW_POTTERY)) return FirePotteryRecipe.preserveProfile(new ItemStack(ModItems.POTTERY), input);
        }
        return ItemStack.EMPTY;
    }

    /** How many pots the machine can take before it reaches one that differs from the first. */
    public static int countSame(List<ConfigurableItemStack> inputs) {
        ItemStack first = ItemStack.EMPTY;
        int count = 0;
        for (ConfigurableItemStack slot : inputs) {
            ItemStack input = slot.toStack();
            if (!input.is(ModItems.RAW_POTTERY)) continue;
            if (first.isEmpty()) first = input;
            else if (!ItemStack.isSameItemSameComponents(first, input)) break;
            count += input.getCount();
        }
        return count;
    }

    public static List<MachineRecipe.ItemOutput> output(ItemStack fired) {
        return List.of(new MachineRecipe.ItemOutput(ItemVariant.of(fired), 1, 1));
    }
}
