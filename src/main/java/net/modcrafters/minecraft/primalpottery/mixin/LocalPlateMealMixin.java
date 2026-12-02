package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlateMealMixin {
    @ModifyExpressionValue(method = "startUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primalpottery$startMeal(ItemStack held) {
        PlateMeal meal = ((PlateMeal.User) this).primalpottery$meal();
        return meal != null && meal.usesHandStack(held) ? meal.serving : held;
    }
}
