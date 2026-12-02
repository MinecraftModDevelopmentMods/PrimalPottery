package net.modcrafters.minecraft.primalpottery.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.block.PlateMeal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
*///?}
abstract class CutleryArmMixin {
    //? if >=26.1 {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void primalpottery$diningArms(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
            float partial, float pitch, InteractionHand hand, float attack, ItemStack stack, float height,
            PoseStack pose, SubmitNodeCollector output, int light, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
    //?} else {
    /*@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void primalpottery$diningArms(net.minecraft.client.player.AbstractClientPlayer player, float partial, float pitch,
            InteractionHand hand, float attack, ItemStack stack, float height, PoseStack pose,
            net.minecraft.client.renderer.MultiBufferSource output, int light, CallbackInfo ci) {
    *///?}
        if (player == null) return;
        PlateMeal meal = ((PlateMeal.User) player).primalpottery$meal();
        if (meal == null || !meal.usesCutlery()) return;
        // The plate renderer draws the diner's skin at the actual utensil grips.
        ci.cancel();
    }
}
