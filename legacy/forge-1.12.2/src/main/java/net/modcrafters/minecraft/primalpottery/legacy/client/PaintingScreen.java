package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.legacy.PaintChannel;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingMenu;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintingScreen extends GuiContainer implements PaintPanel.Canvas {
    private final PaintPanel panel;
    private final PaintingMenu menu;
    private GuiButton undo;
    public PaintingScreen(PaintingMenu menu) {
        super(menu);
        this.menu = menu;
        xSize = PaintPanel.WIDTH;
        ySize = PaintPanel.HEIGHT;
        panel = new PaintPanel(menu, this);
    }
    private int left() { return guiLeft; }
    private int top() { return guiTop; }
    private static String label(String key, Object... args) { return I18n.format("gui.primalpottery.paint." + key,args); }

    @Override public void initGui() {
        super.initGui();
        addButton(new GuiButton(0,left()+94,top()+156,48,18,label("erase")));
        undo = addButton(new GuiButton(1,left()+145,top()+156,44,18,I18n.format("gui.primalpottery.template.undo")));
        addButton(new GuiButton(2,left()+192,top()+156,46,18,I18n.format("gui.done")));
    }
    @Override protected void actionPerformed(GuiButton b) {
        if (b.id == 0) panel.erase();
        else if (b == undo) stroke(PaintBrush.UNDO);
        else mc.player.closeScreen();
    }
    @Override public void drawScreen(int x, int y, float tick) {
        drawDefaultBackground();
        undo.enabled = menu.canUndo();
        super.drawScreen(x,y,tick);
        int color = panel.tank(x-left(), y-top());
        if (color >= 0) drawHoveringText(java.util.Arrays.asList(
                PaintingRegistration.dye(color).getDisplayName(),
                label("volume", menu.volume(color)), label("stock", menu.count(color)),
                label(menu.volume(color) > 0 || menu.count(color) > 0 ? "refill" : "missing")), x, y);
    }
    @Override protected void drawGuiContainerForegroundLayer(int x,int y) {}
    @Override protected void drawGuiContainerBackgroundLayer(float tick, int mx, int my) {
        drawPanel();
    }

    private void drawPanel() {
        panel.draw();
        text(I18n.format("tile.primalpottery.painting_table.name"),33,10,1);
        int dye = panel.selected();
        text(dye < 0 ? label("erase") : PaintingRegistration.dye(dye).getDisplayName(),10,154,1);
        if (dye >= 0) text(label("volume",menu.volume(dye)),10,166,1);
        if (menu.potStack().isEmpty()) { text(label("hold"),119,51,1); text(label("reopen"),119,63,1); }
        else if (menu.profile().isPlate()) { text(label("center"),74,26,.8F); text(label("rim"),74,113,.8F); }
    }

    public void rect(int x,int y,int w,int h,int color) {
        if (w > 0) drawRect(left()+x,top()+y,left()+x+w,top()+y+h,color);
    }
    public void text(String label,int x,int y,float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(left()+x,top()+y,0);
        GlStateManager.scale(scale,scale,1);
        fontRenderer.drawString(label,0,0,0xff392f29);
        GlStateManager.popMatrix();
    }
    public void preview(Pottery pot, float yaw, float tilt) {
        float size = (float)(86 * 32 / Math.max(1, Math.hypot(pot.height(), pot.widestRadius()*2)));
        GlStateManager.pushMatrix();
        GlStateManager.translate(left()+176,top()+74,80);
        GlStateManager.scale(size,-size,size);
        GlStateManager.rotate(tilt,1,0,0);
        GlStateManager.rotate(yaw,0,1,0);
        GlStateManager.translate(0,.5-pot.height()/64,0);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableDepth();
        mc.getRenderItem().renderItem(menu.potStack(), ItemCameraTransforms.TransformType.NONE);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
    public void stroke(int action) { PaintChannel.stroke(menu.windowId, action); }

    @Override public void mouseClicked(int x,int y,int button) throws IOException {
        undo.enabled = menu.canUndo();
        if (!panel.press(x-left(),y-top(),button)) super.mouseClicked(x,y,button);
    }
    @Override public void mouseClickMove(int x,int y,int button,long time) {
        if (!panel.drag(x-left(),y-top(),button)) super.mouseClickMove(x,y,button,time);
    }
    @Override public void mouseReleased(int x,int y,int button) {
        panel.release(); super.mouseReleased(x,y,button);
    }
}
