package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The smelter of Steve's Carts hands out the recipe's fixed result. */
@Pseudo
@Mixin(targets = "vswe.stevescarts.modules.addons.ModuleSmelter", remap = false)
public abstract class StevesCartsSmelterMixin {
    @Unique private ItemStack primalpottery$input = ItemStack.EMPTY;

    @ModifyArg(method = "getRecipeSmelting", at = @At(value = "INVOKE", target = "Lvswe/stevescarts/helpers/RecipeHelper;findSmeltRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"),
            index = 0, require = 0, remap = false)
    private ItemStack primalpottery$rememberInput(ItemStack input) {
        return primalpottery$input = input;
    }

    @ModifyReturnValue(method = "getSmeltingResult", at = @At("RETURN"), require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, primalpottery$input);
    }
}
