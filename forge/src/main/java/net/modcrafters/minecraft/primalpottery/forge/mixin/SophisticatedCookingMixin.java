package net.modcrafters.minecraft.primalpottery.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.forge.FirePotteryRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The furnace upgrades of Sophisticated Backpacks and Sophisticated Storage hand out the recipe's fixed result. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.cooking.CookingLogic", remap = false)
public abstract class SophisticatedCookingMixin {
    @Shadow(remap = false) public abstract ItemStack getCookInput();

    @Shadow(remap = false) public abstract ItemStack getCookOutput();

    @ModifyVariable(method = "canSmelt", at = @At("STORE"), ordinal = 0, require = 0, remap = false)
    private ItemStack primalpottery$checkFired(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, getCookInput(), getCookOutput());
    }

    // The first stack this reads is the input, the second is the result.
    @ModifyVariable(method = "smelt", at = @At("STORE"), ordinal = 1, require = 0, remap = false)
    private ItemStack primalpottery$smeltFired(ItemStack result) {
        return FirePotteryRecipe.preserveProfile(result, getCookInput());
    }
}
