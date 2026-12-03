package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.forge.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.forge.PaintChannel;
import net.modcrafters.minecraft.primalpottery.forge.PaintingMenu;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintingScreen extends AbstractContainerScreen<PaintingMenu> implements PaintPanel.Canvas {
    private final PaintPanel panel;
    private Button undo;
    private GuiGraphics gui;
    public PaintingScreen(PaintingMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = PaintPanel.WIDTH;
        imageHeight = PaintPanel.HEIGHT;
        panel = new PaintPanel(menu, this);
    }
    private int left() { return leftPos; }
    private int top() { return topPos; }
    private static String label(String key, Object... args) { return I18n.get("gui.primalpottery.paint." + key,args); }

    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal(label("erase")), b -> panel.erase()).bounds(left()+94,top()+156,48,18).build());
        undo = addRenderableWidget(Button.builder(Component.translatable("gui.primalpottery.template.undo"),
                b -> stroke(PaintBrush.UNDO)).bounds(left()+145,top()+156,44,18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left()+192,top()+156,46,18).build());
    }
    @Override public void render(GuiGraphics graphics, int mx, int my, float tick) {
        renderBackground(graphics);
        undo.active = menu.canUndo();
        super.render(graphics,mx,my,tick);
        int color = panel.tank(mx-left(), my-top());
        if (color >= 0) graphics.renderComponentTooltip(font, java.util.List.of(
                PaintingRegistration.dye(color).getHoverName(),
                Component.literal(label("volume", menu.volume(color))),
                Component.literal(label("stock", menu.count(color))),
                Component.literal(label(menu.volume(color) > 0 || menu.count(color) > 0 ? "refill" : "missing"))), mx, my);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mx, int my) {}
    @Override protected void renderBg(GuiGraphics graphics, float tick, int mx, int my) {
        gui = graphics; drawPanel(); gui = null;
    }

    private void drawPanel() {
        panel.draw();
        text(I18n.get("block.primalpottery.painting_table"),33,10,1);
        int dye = panel.selected();
        text(dye < 0 ? label("erase") : PaintingRegistration.dye(dye).getHoverName().getString(),10,154,1);
        if (dye >= 0) text(label("volume",menu.volume(dye)),10,166,1);
        if (menu.potStack().isEmpty()) { text(label("hold"),119,51,1); text(label("reopen"),119,63,1); }
        else if (menu.profile().isPlate()) { text(label("center"),74,26,.8F); text(label("rim"),74,113,.8F); }
    }

    public void rect(int x,int y,int w,int h,int color) {
        if (w > 0) gui.fill(left()+x,top()+y,left()+x+w,top()+y+h,color);
    }
    public void text(String label,int x,int y,float scale) {
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(left()+x,top()+y,0);
        pose.scale(scale,scale,1);
        gui.drawString(font,label,0,0,0xff392f29,false);
        pose.popPose();
    }
    public void preview(Pottery pot, float yaw, float tilt) {
        float size = (float)(86 * 32 / Math.max(1, Math.hypot(pot.height(), pot.widestRadius()*2)));
        gui.flush();
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(left()+176,top()+74,80);
        pose.scale(size,-size,size);
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0,.5-pot.height()/64,0);
        minecraft.getItemRenderer().renderStatic(menu.potStack(), ItemDisplayContext.NONE, 0xf000f0,
                OverlayTexture.NO_OVERLAY, pose, gui.bufferSource(), minecraft.level, 0);
        gui.flush();
        pose.popPose();
    }
    public void stroke(int action) { PaintChannel.stroke(menu.containerId, action); }

    @Override public boolean mouseClicked(double x,double y,int button) {
        undo.active = menu.canUndo();
        return panel.press(x-left(),y-top(),button) || super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        return panel.drag(x-left(),y-top(),button) || super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        panel.release(); return super.mouseReleased(x,y,button);
    }
}
