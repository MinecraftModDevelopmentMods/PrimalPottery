package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

//? if >=26.1 {
@Mixin(net.minecraft.client.player.FirstPersonHandsAndItems.class)
//?} else
//@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class PlateMealHandsMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primalpottery$mainHand(ItemStack held) {
        return primalpottery$visual(held, InteractionHand.MAIN_HAND);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primalpottery$offHand(ItemStack held) {
        return primalpottery$visual(held, InteractionHand.OFF_HAND);
    }

    @Unique
    private static ItemStack primalpottery$visual(ItemStack held, InteractionHand hand) {
        PlateMeal meal = ((PlateMeal.User) Minecraft.getInstance().player).primalpottery$meal();
        if (meal == null || meal.hand != hand || !meal.usesHandStack(held)) return held;
        return meal.usesCutlery() ? ItemStack.EMPTY : meal.serving;
    }
}
