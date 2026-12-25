package net.modcrafters.minecraft.primalpottery.forge.mixin;

import com.enderio.core.common.recipes.OutputStack;
import com.enderio.machines.common.io.item.MultiSlotAccess;
import com.enderio.machines.common.recipe.AlloySmeltingRecipe;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ender IO copies the furnace recipes with their fixed results, and smelts up to three items from its slots at once. */
@Pseudo
@Mixin(value = AlloySmeltingRecipe.class, remap = false)
public abstract class EnderIoSmeltingMixin {
    @Shadow(remap = false) @Final private ItemStack output;
    @Shadow(remap = false) @Final private boolean isSmelting;

    @Inject(method = "craft(Lcom/enderio/machines/common/recipe/AlloySmeltingRecipe$ContainerWrapper;Lnet/minecraft/core/RegistryAccess;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void primalpottery$keepShape(AlloySmeltingRecipe.ContainerWrapper machine, RegistryAccess registries, CallbackInfoReturnable<List<OutputStack>> info) {
        if (!isSmelting) return;
        MultiSlotAccess inputs = machine.getSlotAccess();
        ItemStack pot = ItemStack.EMPTY;
        int count = 0;
        // The machine takes from the last slot first. Stop at the first pot that differs, so each one keeps its own shape.
        for (int slot = inputs.size() - 1; slot >= 0; slot--) {
            ItemStack input = inputs.get(slot).getItemStack(machine);
            if (input.isEmpty()) continue;
            if (pot.isEmpty()) pot = input;
            else if (!ItemStack.isSameItemSameTags(pot, input)) break;
            count += input.getCount();
        }
        ItemStack fired = FirePotteryRecipe.preserveProfile(output, pot);
        if (fired == output) return;
        machine.setInputsTaken(Math.min(count, machine.getInputsTaken()));
        info.setReturnValue(List.of(OutputStack.of(fired.copyWithCount(machine.getInputsTaken()))));
    }
}
