package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.forge.WheelEntity;

@Mod.EventBusSubscriber(modid = "primalpottery", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WheelRenderer implements BlockEntityRenderer<WheelEntity> {
    static final ResourceLocation ROTOR = new ResourceLocation("primalpottery", "block/wheel_rotor");
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PrimalPotteryForge.WHEEL_ENTITY.get(), context -> new WheelRenderer());
    }

    @Override public void render(WheelEntity wheel, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(wheel.clay.angle() + (wheel.clay.momentum() > 0 ? partial * 30 : 0)));
        pose.translate(-.5, 0, -.5);
        var rotor = client.getModelManager().getModel(ROTOR);
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.solid()),
                wheel.getBlockState(), rotor, 1, 1, 1, light, overlay);
        pose.translate(.5, 1.5, .5);
        client.getItemRenderer().renderStatic(wheel.visibleClay(), ItemDisplayContext.NONE, light, overlay,
                pose, buffers, wheel.getLevel(), 0);
        pose.popPose();
        pose.pushPose();
        pose.translate(.14, .98, .14);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(.23F, .23F, .23F);
        client.getItemRenderer().renderStatic(wheel.blueprintStack(), ItemDisplayContext.NONE, light, overlay,
                pose, buffers, wheel.getLevel(), 0);
        pose.popPose();
    }
}
