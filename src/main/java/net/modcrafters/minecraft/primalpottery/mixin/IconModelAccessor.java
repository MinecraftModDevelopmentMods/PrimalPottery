package net.modcrafters.minecraft.primalpottery.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >=26.1 {
@Mixin(net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState.class)
public interface IconModelAccessor {
    @Accessor("quads")
    net.minecraft.client.resources.model.geometry.ItemQuads primalpottery$quads();

    @Accessor("specialRenderer")
    net.minecraft.client.renderer.special.SpecialModelRenderer<?> primalpottery$specialRenderer();

    @Accessor("localTransform")
    org.joml.Matrix4f primalpottery$transform();
}
//?} else {
/*@Mixin(net.minecraft.client.renderer.entity.ItemRenderer.class)
public interface IconModelAccessor {
    @Accessor("itemColors")
    net.minecraft.client.color.item.ItemColors primalpottery$colors();
}
*///?}
