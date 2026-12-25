package net.modcrafters.minecraft.primalpottery.forge.mixin;

import com.google.common.collect.Iterators;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import java.util.Iterator;
import java.util.function.Predicate;
import net.modcrafters.minecraft.primalpottery.forge.compat.GregTechSmelting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** GregTech copies the furnace recipes with their fixed results. Hand each machine one made for the pot it holds. */
@Pseudo
@Mixin(value = GTRecipeType.class, remap = false)
public abstract class GregTechFurnaceMixin {
    @Inject(method = "searchRecipe", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void primalpottery$keepShape(IRecipeCapabilityHolder machine, Predicate<GTRecipe> canHandle, CallbackInfoReturnable<Iterator<GTRecipe>> info) {
        if ((Object) this != GTRecipeTypes.FURNACE_RECIPES) return;
        info.setReturnValue(Iterators.transform(info.getReturnValue(), recipe -> GregTechSmelting.forHeldPot(recipe, machine)));
    }
}
