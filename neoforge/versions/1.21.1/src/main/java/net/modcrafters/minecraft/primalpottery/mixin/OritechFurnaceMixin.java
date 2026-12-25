package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Oritech's powered furnace hands out the recipe's fixed result, and only compares item types. */
@Pseudo
@Mixin(targets = "rearth.oritech.block.entity.processing.PoweredFurnaceBlockEntity", remap = false)
public abstract class OritechFurnaceMixin {
    @Shadow(remap = false) private SingleRecipeInput getFurnaceInput() { throw new AssertionError(); }

    @ModifyArg(method = "serverTick", at = @At(value = "INVOKE", target = "canAddToSlot(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"), index = 0, require = 0, remap = false)
    private ItemStack primalpottery$keepApart(ItemStack result, ItemStack output) {
        return FirePotteryRecipe.preserveProfile(result, getFurnaceInput().item(), output);
    }

    @ModifyExpressionValue(method = "craftFurnaceItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/SmeltingRecipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, getFurnaceInput().item());
    }
}
