package net.modcrafters.minecraft.primalpottery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelPart;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
*///?}

/** First-person arm in the same coordinate system as the plate and utensils. */
record DiningArm(boolean right, Vec3 grip, Vec3 elbow,
        //? if >=26.1 {
        AvatarRenderer<?> renderer, Identifier skin, boolean sleeve) {
        //?} else
        //PlayerRenderer renderer, AbstractClientPlayer player) {
    static DiningArm of(AbstractClientPlayer player, boolean right, Vec3 grip, Vec3 elbow) {
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        //? if >=26.1 {
        return new DiningArm(right, grip, elbow, (AvatarRenderer<?>) renderer, player.getSkin().body().texturePath(),
                player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE));
        //?} else
        //return new DiningArm(right, grip, elbow, (PlayerRenderer) renderer, player);
    }

    //? if >=26.1 {
    void draw(PoseStack pose, SubmitNodeCollector output, int light) {
    //?} else
    //void draw(PoseStack pose, MultiBufferSource output, int light) {
        Vec3 reach = grip.subtract(elbow);
        float yaw = (float) Math.atan2(reach.x, reach.z);
        float pitch = (float) Math.atan2(reach.horizontalDistance(), reach.y);
        var rotation = new Quaternionf().rotationY(yaw).rotateX(pitch);
        pose.pushPose();
        pose.translate(grip.x, grip.y, grip.z);
        //? if >=26.1 {
        pose.rotate(rotation);
        //?} else
        //pose.mulPose(rotation);
        // The skin's arm is 12 model pixels long. Keep the wrist width independent of reach.
        pose.scale(20, (float) reach.length() * 16 / 12, 20);
        pose.translate((right ? 6.6 : -6.6) / 16, -11.0 / 16, 0);
        //? if >=26.1 {
        if (right) renderer.renderRightHand(pose, output, light, skin, sleeve);
        else renderer.renderLeftHand(pose, output, light, skin, sleeve);
        //?} else {
        /*if (right) renderer.renderRightHand(pose, output, light, player);
        else renderer.renderLeftHand(pose, output, light, player);
        *///?}
        pose.popPose();
    }
}
