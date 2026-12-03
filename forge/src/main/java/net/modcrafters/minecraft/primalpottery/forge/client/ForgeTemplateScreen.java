package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.modcrafters.minecraft.primalpottery.forge.TemplateChannel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.template.TemplatePanel;

public final class ForgeTemplateScreen extends Screen implements TemplatePanel.Canvas {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("primalpottery", "textures/gui/template_editor.png");
    private final UUID token;
    private final TemplatePanel panel;
    private final ItemStack blankIcon, blueprintIcon;
    private int left, top;
    private Button shape, hollow, shorter, taller, undo;
    private boolean sent;
    private GuiGraphics graphics;
    private BufferBuilder buffer;

    private ForgeTemplateScreen(UUID token, Pottery initial) {
        super(label(initial.size() == Pottery.Size.LARGE ? "large" : "small"));
        this.token = token;
        this.panel = new TemplatePanel(initial);
        TemplateKind blank = initial.size() == Pottery.Size.LARGE ? TemplateKind.LARGE_RAW : TemplateKind.SMALL_RAW;
        blankIcon = new ItemStack(PrimalPotteryForge.template(blank));
        blueprintIcon = new ItemStack(PrimalPotteryForge.template(blank.blueprint()));
    }

    public static void open(UUID token, Pottery initial) {
        Minecraft.getInstance().setScreen(new ForgeTemplateScreen(token, initial));
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("gui.primalpottery.template." + key, args);
    }

    @Override protected void init() {
        left = (width - TemplatePanel.WIDTH) / 2;
        top = (height - TemplatePanel.HEIGHT) / 2;
        shape = button("shape", 9, 146, 45, () -> panel.hollow(false));
        hollow = button("hollow", 55, 146, 48, () -> panel.hollow(true));
        shorter = button("shorter", 106, 146, 16, () -> panel.resize(-1));
        taller = button("taller", 177, 146, 16, () -> panel.resize(1));
        undo = button("undo", 196, 146, 43, panel::undo);
        button("stamp", 146, 181, 93, () -> {
            sent = true;
            TemplateChannel.finish(token, panel.shape().discs());
            minecraft.setScreen(null);
        });
    }

    private Button button(String key, int x, int y, int w, Runnable press) {
        return addRenderableWidget(Button.builder(label(key), b -> press.run()).bounds(left + x, top + y, w, 18).build());
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() {
        if (!sent && minecraft.getConnection() != null) TemplateChannel.finish(token, java.util.List.of());
        super.removed();
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        return panel.begin(x - left, y - top, button) || super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return panel.drag(x - left, y - top, button) || super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        panel.release();
        return super.mouseReleased(x, y, button);
    }

    @Override public void render(GuiGraphics gui, int mx, int my, float partialTick) {
        renderBackground(gui);
        gui.blit(BACKGROUND, left, top, 0, 0, TemplatePanel.WIDTH, TemplatePanel.HEIGHT, 256, 256);
        graphics = gui;
        panel.draw(this, left, top);
        graphics = null;
        gui.renderItem(blankIcon, left + 8, top + 3);
        gui.renderItem(blueprintIcon, left + 8, top + 182);
        PotteryType type = panel.info().type();
        gui.drawString(font, title, left + 28, top + 8, 0xff403c37, false);
        Component h = label("height", panel.heightLabel());
        gui.drawString(font, h, left + 150 - font.width(h) / 2, top + 151, 0xff403c37, false);
        gui.drawString(font, label(panel.hint(mx - left, my - top)), left + 9, top + 167, 0xff403c37, false);
        Component kind = type.isVessel() || type.isServingDish()
                ? Component.translatable(type.shapeKey()) : Component.literal(type.label());
        gui.drawString(font, kind, left + 28, top + 181, 0xff403c37, false);
        if (!type.isServingDish()) {
            gui.drawString(font, label("volume", panel.info().volume()), left + 28, top + 192, 0xff51473d, false);
        }
        shape.active = panel.hollow();
        hollow.active = !panel.hollow();
        shorter.active = panel.canResize(-1);
        taller.active = panel.canResize(1);
        undo.active = panel.canUndo();
        super.render(gui, mx, my, partialTick);
    }

    public void fill(int x, int y, int right, int bottom, int color) { graphics.fill(x, y, right, bottom, color); }

    public void beginQuads() {
        graphics.flush();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }
    public void vertex(float x, float y, int color) {
        buffer.vertex(graphics.pose().last().pose(), x, y, 0).color(color).endVertex();
    }
    public void endQuads() { BufferUploader.drawWithShader(buffer.end()); }
}
