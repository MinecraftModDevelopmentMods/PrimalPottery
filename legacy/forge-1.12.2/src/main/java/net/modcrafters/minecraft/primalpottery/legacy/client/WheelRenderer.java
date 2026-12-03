package net.modcrafters.minecraft.primalpottery.legacy.client;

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
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + .14, y + .98, z + .14);
        GlStateManager.rotate(90, 1, 0, 0);
        GlStateManager.scale(.23, .23, .23);
        items.renderItem(wheel.blueprintStack(), ItemCameraTransforms.TransformType.NONE);
        GlStateManager.popMatrix();
    }
}
