package net.modcrafters.minecraft.primalpottery.forge.mixin;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Railcraft's steam oven hands out the recipe's fixed result. */
@Pseudo
@Mixin(targets = "mods.railcraft.world.module.SteamOvenModule", remap = false)
public abstract class SteamOvenMixin {
    @Unique private ItemStack primalpottery$input = ItemStack.EMPTY;

    @Inject(method = "getRecipe", at = @At("HEAD"), require = 0, remap = false)
    private void primalpottery$rememberInput(ItemStack input, CallbackInfoReturnable<Optional<SmeltingRecipe>> info) {
        primalpottery$input = input;
    }

    // The first stack this reads is the input, the second is its result.
    @ModifyVariable(method = "craftAndPush", at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$keepShape(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, primalpottery$input);
    }
}
