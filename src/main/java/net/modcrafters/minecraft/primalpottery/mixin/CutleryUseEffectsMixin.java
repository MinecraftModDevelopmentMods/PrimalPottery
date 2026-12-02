package net.modcrafters.minecraft.primalpottery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla moved the periodic eating effects from the user to the consumable component.
//? if >=26.1 {
@Mixin(ItemStack.class)
//?} else
//@Mixin(LivingEntity.class)
abstract class CutleryUseEffectsMixin {
    //? if >=26.1 {
    @ModifyExpressionValue(method = "onUseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/component/Consumable;shouldEmitParticlesAndSounds(I)Z"))
    private boolean primalpottery$chewOnBite(boolean vanilla, Level level, LivingEntity user, int remaining) {
    //?} else {
    /*@ModifyExpressionValue(method = "updateUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;shouldTriggerItemUseEffects()Z"))
    private boolean primalpottery$chewOnBite(boolean vanilla) {
        LivingEntity user = (LivingEntity) (Object) this;
        int remaining = user.getUseItemRemainingTicks();
    *///?}
        PlateMeal meal = ((PlateMeal.User) user).primalpottery$meal();
        return meal != null && meal.usesCutlery() ? meal.chewNow(remaining) : vanilla;
    }
}
