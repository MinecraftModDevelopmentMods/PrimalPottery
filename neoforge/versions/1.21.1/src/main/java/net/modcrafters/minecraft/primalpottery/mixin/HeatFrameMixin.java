package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** PneumaticCraft's heat frame puts the recipe's fixed result back in the container. */
@Pseudo
@Mixin(targets = "me.desht.pneumaticcraft.common.entity.semiblock.HeatFrameEntity", remap = false)
public abstract class HeatFrameMixin {
    @ModifyExpressionValue(method = "/^lambda\\$tryCookSlot\\$/", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/SmeltingRecipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, IItemHandler items, int slot, SmeltingRecipe recipe) {
        return FirePotteryRecipe.preserveProfile(result, items.getStackInSlot(slot));
    }
}
