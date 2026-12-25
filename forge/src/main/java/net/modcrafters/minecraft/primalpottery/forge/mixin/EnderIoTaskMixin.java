package net.modcrafters.minecraft.primalpottery.forge.mixin;

import com.enderio.core.common.recipes.OutputStack;
import com.enderio.machines.common.blockentity.task.CraftingMachineTask;
import com.enderio.machines.common.recipe.AlloySmeltingRecipe;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Ender IO settles the result when it starts and takes the inputs when it's done. Someone may have swapped the pot by then. */
@Pseudo
@Mixin(value = CraftingMachineTask.class, remap = false)
public abstract class EnderIoTaskMixin {
    @Shadow(remap = false) @Final protected Level level;
    @Shadow(remap = false) @Final protected Container container;

    @Shadow(remap = false) public abstract com.enderio.machines.common.recipe.MachineRecipe<?> getRecipe();

    @ModifyVariable(method = "placeOutputs", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private List<OutputStack> primalpottery$fireWhatIsThere(List<OutputStack> outputs) {
        if (outputs.size() != 1 || !outputs.get(0).getItem().is(PrimalPotteryForge.ITEM.get())) return outputs;
        return getRecipe() instanceof AlloySmeltingRecipe recipe && recipe.isSmelting() && container instanceof AlloySmeltingRecipe.ContainerWrapper machine
                ? recipe.craft(machine, level.registryAccess()) : outputs;
    }
}
