package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.dining.DiningRenderer;

public final class PotContentsRenderer extends TileEntitySpecialRenderer<PaintedPotEntity> {
    @Override public void render(PaintedPotEntity tile, double x, double y, double z, float partial, int destroy, float alpha) {
        DiningRenderer.draw(tile, x, y, z, partial);
    }
}
