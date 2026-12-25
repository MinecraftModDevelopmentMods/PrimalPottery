package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Railcraft's steam oven hands out the recipe's fixed result. */
@Pseudo
@Mixin(targets = "mods.railcraft.world.module.SteamOvenModule", remap = false)
public abstract class SteamOvenMixin {
    // The first stack this reads is the input, the second is its result.
    @ModifyVariable(method = "craftAndPush", at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result, @Local(ordinal = 0) ItemStack input) {
        return FirePotteryRecipe.preserveProfile(result, input);
    }
}
