package net.modcrafters.minecraft.primalpottery.forge.mixin;

import commoble.jumbofurnace.recipes.ClaimableRecipeWrapper;
import commoble.jumbofurnace.recipes.JumboFurnaceRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.items.IItemHandler;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Jumbo Furnace copies the furnace recipes with their fixed results. Each pot it claims gets a copy of its own. */
@Pseudo
@Mixin(value = ClaimableRecipeWrapper.class, remap = false)
public abstract class JumboFurnaceMixin {
    @Shadow(remap = false) public abstract IItemHandler getUnusedInputs();

    @ModifyVariable(method = "matchAndClaimInputs", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private Recipe<ClaimableRecipeWrapper> primalpottery$keepShape(Recipe<ClaimableRecipeWrapper> recipe) {
        if (!(recipe instanceof JumboFurnaceRecipe jumbo)) return recipe;
        IItemHandler inputs = getUnusedInputs();
        for (int slot = 0; slot < inputs.getSlots(); slot++) {
            // The furnace claims the first stack that fits, which is this one.
            ItemStack fired = FirePotteryRecipe.preserveProfile(jumbo.result, inputs.getStackInSlot(slot));
            if (fired != jumbo.result) return new JumboFurnaceRecipe(jumbo.type, jumbo.id, jumbo.group, jumbo.ingredients, fired, jumbo.experience);
        }
        return recipe;
    }
}
