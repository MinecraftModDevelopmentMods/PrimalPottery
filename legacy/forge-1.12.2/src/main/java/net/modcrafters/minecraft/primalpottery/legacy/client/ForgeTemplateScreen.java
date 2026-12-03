package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.io.IOException;
import java.util.Collections;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.primalpottery.legacy.TemplateChannel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.template.TemplatePanel;
import org.lwjgl.opengl.GL11;

public final class ForgeTemplateScreen extends GuiScreen implements TemplatePanel.Canvas {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("primalpottery", "textures/gui/template_editor.png");
    private final UUID token;
    private final TemplatePanel panel;
    private final ItemStack blankIcon, blueprintIcon;
    private int left, top;
    private GuiButton shape, hollow, shorter, taller, undo, stamp;
    private BufferBuilder buffer;
    private boolean sent;

    private ForgeTemplateScreen(UUID token, Pottery initial) {
        this.token = token;
        this.panel = new TemplatePanel(initial);
        TemplateKind blank = initial.size() == Pottery.Size.LARGE ? TemplateKind.LARGE_RAW : TemplateKind.SMALL_RAW;
        blankIcon = new ItemStack(PrimalPotteryForge.template(blank));
        blueprintIcon = new ItemStack(PrimalPotteryForge.template(blank.blueprint()));
    }

    public static void openOnClientThread(UUID token, Pottery initial) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> mc.displayGuiScreen(new ForgeTemplateScreen(token, initial)));
    }

    private static String label(String key, Object... args) { return I18n.format("gui.primalpottery.template." + key, args); }

    @Override public void initGui() {
        left = (width - TemplatePanel.WIDTH) / 2;
        top = (height - TemplatePanel.HEIGHT) / 2;
        shape = button("shape", 9, 146, 45);
        hollow = button("hollow", 55, 146, 48);
        shorter = button("shorter", 106, 146, 16);
        taller = button("taller", 177, 146, 16);
        undo = button("undo", 196, 146, 43);
        stamp = button("stamp", 146, 181, 93);
    }
    private GuiButton button(String key, int x, int y, int w) {
        return addButton(new GuiButton(buttonList.size(), left + x, top + y, w, 18, label(key)));
    }

    @Override protected void actionPerformed(GuiButton button) {
        if (button == shape || button == hollow) panel.hollow(button == hollow);
        else if (button == shorter || button == taller) panel.resize(button == taller ? 1 : -1);
        else if (button == undo) panel.undo();
        else if (button == stamp) {
            sent = true;
            TemplateChannel.finish(token, panel.shape().discs());
            mc.displayGuiScreen(null);
        }
    }

    @Override public boolean doesGuiPauseGame() { return false; }
    @Override public void onGuiClosed() {
        if (!sent && mc.getConnection() != null) TemplateChannel.finish(token, Collections.emptyList());
    }

    @Override public void mouseClicked(int x, int y, int button) throws IOException {
        if (!panel.begin(x - left, y - top, button)) super.mouseClicked(x, y, button);
    }
    @Override public void mouseClickMove(int x, int y, int button, long time) {
        if (!panel.drag(x - left, y - top, button)) super.mouseClickMove(x, y, button, time);
    }
    @Override public void mouseReleased(int x, int y, int button) {
        panel.release();
        super.mouseReleased(x, y, button);
    }

    @Override public void drawScreen(int mx, int my, float partialTick) {
        drawDefaultBackground();
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawModalRectWithCustomSizedTexture(left, top, 0, 0, TemplatePanel.WIDTH, TemplatePanel.HEIGHT, 256, 256);
        panel.draw(this, left, top);
        itemRender.renderItemAndEffectIntoGUI(blankIcon, left + 8, top + 3);
        itemRender.renderItemAndEffectIntoGUI(blueprintIcon, left + 8, top + 182);
        PotteryType type = panel.info().type();
        Pottery pot = panel.shape();
        fontRenderer.drawString(label(pot.size() == Pottery.Size.LARGE ? "large" : "small"), left + 28, top + 8, 0xff403c37);
        String h = label("height", panel.heightLabel());
        fontRenderer.drawString(h, left + 150 - fontRenderer.getStringWidth(h) / 2, top + 151, 0xff403c37);
        fontRenderer.drawString(label(panel.hint(mx - left, my - top)), left + 9, top + 167, 0xff403c37);
        String kind = type.isVessel() || type.isServingDish()
                ? I18n.format(type.shapeKey()) : type.label();
        fontRenderer.drawString(kind, left + 28, top + 181, 0xff403c37);
        if (!type.isServingDish()) {
            fontRenderer.drawString(label("volume", panel.info().volume()), left + 28, top + 192, 0xff51473d);
        }
        shape.enabled = panel.hollow();
        hollow.enabled = !panel.hollow();
        shorter.enabled = panel.canResize(-1);
        taller.enabled = panel.canResize(1);
        undo.enabled = panel.canUndo();
        super.drawScreen(mx, my, partialTick);
    }

    public void fill(int x, int y, int right, int bottom, int color) { drawRect(x, y, right, bottom, color); }
    public void beginQuads() {
        GlStateManager.disableTexture2D();
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
    }
    public void vertex(float x, float y, int color) {
        buffer.pos(x, y, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255).endVertex();
    }
    public void endQuads() {
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }
}
