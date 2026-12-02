package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class PlateMealMixin implements PlateMeal.User {
    @Unique private @Nullable PlateMeal primalpottery$meal;
    @Unique private boolean primalpottery$finishingOnRelease;
    @Shadow protected abstract void completeUsingItem();

    public @Nullable PlateMeal primalpottery$meal() {
        return primalpottery$meal;
    }

    public void primalpottery$setMeal(@Nullable PlateMeal meal) {
        primalpottery$meal = meal;
    }

    @Inject(method = "releaseUsingItem", at = @At("HEAD"), cancellable = true)
    private void primalpottery$releaseLastBite(CallbackInfo ci) {
        if (primalpottery$meal != null && !primalpottery$finishingOnRelease && (Object) this instanceof ServerPlayer player
                && primalpottery$meal.canFinishOnRelease(player)) {
            // Use the ordinary server completion path for nutrition, item effects and the plate remainder.
            primalpottery$finishingOnRelease = true;
            try {
                completeUsingItem();
            } finally {
                primalpottery$finishingOnRelease = false;
            }
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method = {"startUsingItem", "updatingUsingItem", "completeUsingItem"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primalpottery$useServing(ItemStack held) {
        return primalpottery$meal != null && primalpottery$meal.usesHandStack(held) ? primalpottery$meal.serving : held;
    }

    @ModifyExpressionValue(method = {"startUsingItem", "getTicksUsingItem()I"}, at = @At(value = "INVOKE",
            //? if >=1.21 {
            target = "Lnet/minecraft/world/item/ItemStack;getUseDuration(Lnet/minecraft/world/entity/LivingEntity;)I"))
            //?} else
            //target = "Lnet/minecraft/world/item/ItemStack;getUseDuration()I"))
    private int primalpottery$diningDuration(int duration) {
        return primalpottery$meal != null && primalpottery$meal.usesCutlery()
                ? net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity.Diner.mealDuration(duration) : duration;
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

    @Inject(method = "spawnItemParticles", at = @At("HEAD"), cancellable = true)
    private void primalpottery$cutleryCrumbs(ItemStack item, int count, CallbackInfo ci) {
        if (primalpottery$meal != null && primalpottery$meal.usesCutlery()) ci.cancel();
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
            primalpottery$meal.stop(player);
            primalpottery$meal = null;
        }
    }
}
