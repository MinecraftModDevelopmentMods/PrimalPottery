package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Neo Vitae's furnace array drops the recipe's fixed result. */
@Pseudo
@Mixin(targets = "com.breakinblocks.neovitae.common.alchemyarray.AlchemyArrayEffectFurnace", remap = false)
public abstract class NeoVitaeFurnaceMixin {
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/SmeltingRecipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, @Local(ordinal = 0) ItemStack input) {
        return FirePotteryRecipe.preserveProfile(result, input);
    }
}
