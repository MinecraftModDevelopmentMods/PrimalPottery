package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Nature's Aura only heats a furnace whose output matches the recipe's fixed result, so it would stop after one pot. */
@Pseudo
@Mixin(targets = "de.ellpeck.naturesaura.blocks.tiles.BlockEntityFurnaceHeater", remap = false)
public abstract class FurnaceHeaterMixin {
    @ModifyExpressionValue(method = "isReady", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/AbstractCookingRecipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, AbstractFurnaceBlockEntity furnace) {
        return FirePotteryRecipe.preserveProfile(result, furnace.getItem(0));
    }
}
