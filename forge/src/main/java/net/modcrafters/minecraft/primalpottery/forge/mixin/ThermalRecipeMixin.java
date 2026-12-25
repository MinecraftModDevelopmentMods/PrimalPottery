package net.modcrafters.minecraft.primalpottery.forge.mixin;

import cofh.thermal.lib.util.recipes.IMachineInventory;
import cofh.thermal.lib.util.recipes.internal.BaseMachineRecipe;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Thermal's machine recipes have fixed results, so a pot fired by recipes/compat/thermal_furnace.json would lose its shape and dye. */
@Pseudo
@Mixin(value = BaseMachineRecipe.class, remap = false)
public abstract class ThermalRecipeMixin {
    @Inject(method = "getOutputItems", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void primalpottery$keepShape(IMachineInventory machine, CallbackInfoReturnable<List<ItemStack>> info) {
        List<ItemStack> results = info.getReturnValue();
        if (results.size() != 1 || machine.inputSlots().isEmpty()) return;
        ItemStack fired = FirePotteryRecipe.preserveProfile(results.get(0), machine.inputSlots().get(0).getItemStack());
        if (fired != results.get(0)) info.setReturnValue(List.of(fired));
    }
}
