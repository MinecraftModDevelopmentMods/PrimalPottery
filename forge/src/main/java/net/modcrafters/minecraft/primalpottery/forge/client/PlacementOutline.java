package net.modcrafters.minecraft.primalpottery.forge.client;

import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.forge.PotBounds;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Dist.CLIENT)
public final class PlacementOutline {
    @SubscribeEvent public static void draw(RenderHighlightEvent.Block event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || client.level == null) return;
        var held = player.getMainHandItem().isEmpty() ? player.getOffhandItem() : player.getMainHandItem();
        if (!PaintingRegistration.isPot(held)) return;
        var hit = event.getTarget();
        var pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        var entity = client.level.getBlockEntity(pos);
        if (!(entity instanceof PaintedPotEntity)) {
            if (face != Direction.UP) return;
            pos = pos.above();
            entity = client.level.getBlockEntity(pos);
        }
        double x = hit.getLocation().x - pos.getX() - face.getStepX() * 1e-6;
        double z = hit.getLocation().z - pos.getZ() - face.getStepZ() * 1e-6;
        Pottery shape = PaintedPotEntity.fromStack(held);
        int slot = entity instanceof PaintedPotEntity pots
                ? pots.layout().destination(shape, x, z, player.isShiftKeyDown(), face.getStepX(), face.getStepZ())
                : PotteryLayout.preferred(shape, x, z);
        if (slot < 0) return;
        var camera = event.getCamera().getPosition();
        var box = PotBounds.box(slot, shape).move(pos).move(-camera.x, -camera.y, -camera.z);
        LevelRenderer.renderLineBox(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.lines()),
                box.inflate(.002), 0, 0, 0, .42F);
        event.setCanceled(true);
    }
    private PlacementOutline() {}
}
