package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class PlateMealMixin implements PlateMeal.User {
    @Unique private @Nullable PlateMeal primalpottery$meal;

    public @Nullable PlateMeal primalpottery$meal() {
        return primalpottery$meal;
    }

    public void primalpottery$setMeal(@Nullable PlateMeal meal) {
        primalpottery$meal = meal;
    }

    @ModifyExpressionValue(method = {"startUsingItem", "updatingUsingItem", "completeUsingItem"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primalpottery$useServing(ItemStack held) {
        return primalpottery$meal != null && held.isEmpty() ? primalpottery$meal.serving : held;
    }

    @Inject(method = "updatingUsingItem", at = @At("HEAD"), cancellable = true)
    private void primalpottery$checkPlate(CallbackInfo ci) {
        if (primalpottery$meal == null) return;
        Player player = (Player) (Object) this;
        if (!primalpottery$meal.canContinue(player)) {
            player.stopUsingItem();
            ci.cancel();
        } else {
            primalpottery$meal.emitCrumb(player);
        }
    }

    @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setItemInHand(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;)V"))
    private void primalpottery$routeRemainder(LivingEntity entity, InteractionHand hand, ItemStack result, Operation<Void> original) {
        if (primalpottery$meal == null) original.call(entity, hand, result);
        else primalpottery$meal.setRemainder(result);
    }

    @Inject(method = "completeUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;stopUsingItem()V"))
    private void primalpottery$finishMeal(CallbackInfo ci) {
        if (primalpottery$meal != null) primalpottery$meal.finish((Player) (Object) this);
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void primalpottery$clearMeal(CallbackInfo ci) {
        if (primalpottery$meal != null) {
            Player player = (Player) (Object) this;
            primalpottery$meal.showToObservers(player, player.getItemInHand(primalpottery$meal.hand));
            primalpottery$meal = null;
        }
    }
}
