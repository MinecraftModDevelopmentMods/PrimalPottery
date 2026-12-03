package net.modcrafters.minecraft.primalpottery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import org.jspecify.annotations.Nullable;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/** A pottery design and the surface it wraps. Queued draws retain their atlas tile until rendered. */
record PaintLayer(Mesh surface, FacePaint pattern) {
    static @Nullable PaintLayer of(Mesh vessel, Pottery pottery, double width) {
        return FacePaint.EMPTY.equals(pottery.paint()) ? null
                : new PaintLayer(vessel.paintSurface(0, 0, 0, pottery, width), pottery.paint());
    }

    //? if >=26.1 {
    void submit(PoseStack pose, SubmitNodeCollector collector, int light) {
        var tile = PaintAtlas.forDisplay(pattern);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(tile.page().texture),
                (entry, buffer) -> Sprites.drawPaint(surface, tile, buffer, entry, light));
    }
    //?} else {
    /*RenderType draw(PoseStack pose, MultiBufferSource buffers, int light, boolean shade) {
        var tile = PaintAtlas.forDisplay(pattern);
        var type = RenderType.entityCutout(tile.page().texture);
        Sprites.drawPaint(surface, tile, buffers.getBuffer(type), pose.last(), light, shade);
        return type;
    }
    *///?}
}
