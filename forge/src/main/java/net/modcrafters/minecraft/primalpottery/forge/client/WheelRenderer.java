package net.modcrafters.minecraft.primalpottery.forge.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.modcrafters.minecraft.primalpottery.wheel.WheelGuides;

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

    private final Map<net.minecraft.world.item.ItemStack, WheelGuides> guides = new WeakHashMap<>();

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
        if (wheel.blueprintStack().isEmpty()) return;
        var boards = guides.computeIfAbsent(wheel.blueprintStack(), ignored -> new WheelGuides(wheel.templateProfile()));
        var wood = client.getBlockRenderer().getBlockModel(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState()).getParticleIcon();
        var output = buffers.getBuffer(RenderType.solid());
        boards.draw((x, y, z, u, v, nx, ny, nz) -> output.vertex(pose.last().pose(), x, y, z).color(255,255,255,255)
                .uv(wood.getU(u), wood.getV(v)).overlayCoords(overlay).uv2(light)
                .normal(pose.last().normal(), nx, ny, nz).endVertex());
    }
}
