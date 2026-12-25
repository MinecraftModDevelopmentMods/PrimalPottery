package net.modcrafters.minecraft.primalpottery.forge.compat;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;

/** Only load this class when GregTech is installed. */
public final class GregTechSmelting {
    private GregTechSmelting() {}

    /** Narrows a recipe that fires any raw pot down to the first one in the machine, so it can't take one shape and hand out another. */
    public static GTRecipe forHeldPot(GTRecipe recipe, IRecipeCapabilityHolder machine) {
        if (recipe == null) return null;
        List<Content> outputs = recipe.outputs.get(ItemRecipeCapability.CAP);
        if (outputs == null || outputs.size() != 1 || !(outputs.get(0).content instanceof Ingredient output) || output.getItems().length != 1) return recipe;
        ItemStack result = output.getItems()[0];
        for (IRecipeHandler<?> items : machine.getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP)) {
            for (Object content : items.getContents()) {
                if (!(content instanceof ItemStack input)) continue;
                ItemStack fired = FirePotteryRecipe.preserveProfile(result, input);
                if (fired == result) continue;
                GTRecipe narrowed = recipe.copy();
                narrowed.inputs.put(ItemRecipeCapability.CAP, List.of(item(input, narrowed.inputs.get(ItemRecipeCapability.CAP).get(0))));
                narrowed.outputs.put(ItemRecipeCapability.CAP, List.of(item(fired, outputs.get(0))));
                return narrowed;
            }
        }
        return recipe;
    }

    private static Content item(ItemStack stack, Content old) {
        return new Content(SizedIngredient.create(stack.copyWithCount(1)), old.chance, old.maxChance, old.tierChanceBoost);
    }
}
