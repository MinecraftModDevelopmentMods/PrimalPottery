package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.modcrafters.minecraft.primalpottery.wheel.WheelGuides;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.legacy.WheelEntity;

public final class WheelRenderer extends TileEntitySpecialRenderer<WheelEntity> {
    private static final ModelResourceLocation ROTOR = new ModelResourceLocation("primalpottery:wheel_rotor", "inventory");
    private final ItemStack wheelItem = new ItemStack(PrimalPotteryForge.WHEEL);

    private final Map<ItemStack, WheelGuides> guides = new WeakHashMap<>();

    @Override public void render(WheelEntity wheel, double x, double y, double z, float partial, int destroy, float alpha) {
        Minecraft client = Minecraft.getMinecraft();
        RenderItem items = client.getRenderItem();
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + .5, y + .5, z + .5);
        GlStateManager.rotate(wheel.clay.angle() + (wheel.clay.momentum() > 0 ? partial * 30 : 0), 0, 1, 0);
        items.renderItem(wheelItem, client.getBlockRendererDispatcher().getBlockModelShapes().getModelManager().getModel(ROTOR));
        GlStateManager.translate(0, 1, 0);
        items.renderItem(wheel.visibleClay(), ItemCameraTransforms.TransformType.NONE);
        GlStateManager.popMatrix();
        if (wheel.blueprintStack().isEmpty()) return;
        WheelGuides boards = guides.computeIfAbsent(wheel.blueprintStack(), ignored -> new WheelGuides(wheel.templateProfile()));
        net.minecraft.client.renderer.texture.TextureAtlasSprite wood = client.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/planks_oak");
        net.minecraft.client.renderer.Tessellator tessellator = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder output = tessellator.getBuffer();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        output.begin(org.lwjgl.opengl.GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX_NORMAL);
        boards.draw((vx, vy, vz, u, v, nx, ny, nz) -> output.pos(vx, vy, vz)
                .tex(wood.getInterpolatedU(u), wood.getInterpolatedV(v)).normal(nx, ny, nz).endVertex());
        tessellator.draw();
        GlStateManager.popMatrix();
    }
}
