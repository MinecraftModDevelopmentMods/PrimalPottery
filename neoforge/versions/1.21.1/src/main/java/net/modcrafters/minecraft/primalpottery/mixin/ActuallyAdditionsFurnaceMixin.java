package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Actually Additions' powered furnace hands out the recipe's fixed result, and only compares item types. */
@Pseudo
@Mixin(targets = "de.ellpeck.actuallyadditions.mod.tile.TileEntityPoweredFurnace", remap = false)
public abstract class ActuallyAdditionsFurnaceMixin {
    @ModifyReturnValue(method = "getOutputForInput", at = @At("RETURN"), require = 0, remap = false)
    private Optional<ItemStack> primalpottery$keepShape(Optional<ItemStack> result, ItemStack input) {
        return result.map(stack -> FirePotteryRecipe.preserveProfile(stack, input));
    }

    @ModifyReturnValue(method = "canSmeltOn", at = @At("RETURN"), require = 0, remap = false)
    private boolean primalpottery$keepApart(boolean fits, @Local(ordinal = 0) ItemStack input, @Local(ordinal = 1) ItemStack output) {
        return fits && (output.isEmpty() || !FirePotteryRecipe.preserveProfile(output, input, output).isEmpty());
    }
}
