package net.modcrafters.minecraft.primalpottery.mixin;

import com.enderio.enderio.content.machines.alloy.AlloySmeltingRecipe;
import com.enderio.enderio.foundation.inventory.MultiSlotAccess;
import com.enderio.enderio.foundation.task.CraftingMachineTask;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Ender IO smelts up to three items from its slots at once. Only take pots that are the same, so each one keeps its shape. */
@Pseudo
@Mixin(targets = "com.enderio.enderio.content.machines.alloy.AlloySmelterBlockEntity$AlloySmeltingMachineTask", remap = false)
public abstract class EnderIoTaskMixin {
    @Shadow(remap = false) @Final private MultiSlotAccess inputs;
    @Unique private ItemStack primalpottery$pot = ItemStack.EMPTY;

    @ModifyReturnValue(method = "countSmeltingInputs", at = @At("RETURN"), require = 0, remap = false)
    private int primalpottery$countSamePots(int count) {
        ItemStack pot = primalpottery$nextPot();
        if (!pot.is(ModItems.RAW_POTTERY)) return count;
        int same = 0;
        for (int slot = inputs.size() - 1; slot >= 0; slot--) {
            ItemStack input = primalpottery$stack(slot);
            if (input.isEmpty()) continue;
            if (!ItemStack.isSameItemSameComponents(pot, input)) break;
            same += input.getCount();
        }
        return Math.min(count, same);
    }

    // The machine takes its inputs when it's done. Someone may have swapped the pot by then.
    @ModifyReturnValue(method = "shouldRecomputeOutputs(Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe;)Z", at = @At("RETURN"), require = 0, remap = false)
    private boolean primalpottery$noticeSwap(boolean recompute, AlloySmeltingRecipe recipe) {
        ItemStack pot = primalpottery$nextPot();
        return recompute || recipe.isSmelting() && pot.is(ModItems.RAW_POTTERY) && !ItemStack.isSameItemSameComponents(pot, primalpottery$pot);
    }

    @ModifyReturnValue(method = "prepareToDetermineOutputs(Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe;Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe$Input;)Lcom/enderio/enderio/content/machines/alloy/AlloySmeltingRecipe$Input;",
            at = @At("RETURN"), require = 0, remap = false)
    private AlloySmeltingRecipe.Input primalpottery$useNextPot(AlloySmeltingRecipe.Input input, AlloySmeltingRecipe recipe) {
        ItemStack pot = primalpottery$nextPot();
        if (!recipe.isSmelting() || !pot.is(ModItems.RAW_POTTERY)) return input;
        primalpottery$pot = pot.copy();
        return new AlloySmeltingRecipe.Input(List.of(primalpottery$pot), input.inputsConsumed());
    }

    /** The machine takes from the last slot first. */
    @Unique
    private ItemStack primalpottery$nextPot() {
        for (int slot = inputs.size() - 1; slot >= 0; slot--) {
            if (!primalpottery$stack(slot).isEmpty()) return primalpottery$stack(slot);
        }
        return ItemStack.EMPTY;
    }

    @Unique
    private ItemStack primalpottery$stack(int slot) {
        return inputs.get(slot).getItemStack(((CraftingMachineTask<?, ?>) (Object) this).getInventory());
    }
}
