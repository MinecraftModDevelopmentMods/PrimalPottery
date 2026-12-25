package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Create's fans hand out the recipe's fixed result, so a fired pot would lose its shape and dye. */
@Pseudo
@Mixin(targets = "com.simibubi.create.foundation.recipe.RecipeApplier", remap = false)
public abstract class CreateRecipeMixin {
    @ModifyVariable(method = "applyRecipeOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Recipe;)Ljava/util/List;",
            at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private static ItemStack primalpottery$keepShape(ItemStack result, Level level, ItemStack input) {
        return FirePotteryRecipe.preserveProfile(result, input);
    }
}
