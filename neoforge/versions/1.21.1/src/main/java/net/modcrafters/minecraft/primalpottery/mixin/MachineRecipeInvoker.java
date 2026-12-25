package net.modcrafters.minecraft.primalpottery.mixin;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(value = MachineRecipe.class, remap = false)
public interface MachineRecipeInvoker {
    @Invoker(value = "<init>", remap = false)
    static MachineRecipe primalpottery$create(MachineRecipeType type) { throw new AssertionError(); }
}
