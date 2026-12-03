package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.forge.dining.DiningRenderer;

@Mod.EventBusSubscriber(modid = "primalpottery", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PotContentsRenderer implements BlockEntityRenderer<PaintedPotEntity> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PrimalPotteryForge.ENTITY.get(), context -> new PotContentsRenderer());
    }

    @Override public boolean shouldRender(PaintedPotEntity tile, Vec3 camera) {
        return tile.dining.hasVisuals() && BlockEntityRenderer.super.shouldRender(tile, camera);
    }

    @Override public void render(PaintedPotEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
                                 int light, int overlay) {
        DiningRenderer.draw(tile, partial, pose, buffers, light, overlay);
    }
}
