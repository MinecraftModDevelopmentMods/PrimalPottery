package net.modcrafters.minecraft.primalpottery.client;

import net.modcrafters.minecraft.primalpottery.pottery.PaintColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.menu.PaintingMenu;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
//? if >=26.1
import net.minecraft.client.input.MouseButtonEvent;

public final class PaintingScreen extends AbstractContainerScreen<PaintingMenu> {
    private static final int WIDTH = 248, HEIGHT = 182;
    private static final int GRID_X = 10, GRID_Y = 26, PIXEL = 6;
    private static final int PREVIEW_X = 114, PREVIEW_Y = 25, PREVIEW_WIDTH = 124, PREVIEW_HEIGHT = 98;
    private static final int SWATCH_SIZE = 12, STRIDE = 14;
    private static final int TANK_X = (WIDTH - (FacePaint.COLORS - 1) * STRIDE - SWATCH_SIZE) / 2;
    private static final int TANK_Y = 127, COUNT_Y = TANK_Y + SWATCH_SIZE + 5;
    private int selected = DyeColor.WHITE.getId();
    private int columns = FacePaint.SIDE;
    private int lastCell = -1;
    private float yaw;
    private float tilt = 30;
    private boolean turning;
    private ItemStack cached = ItemStack.EMPTY;
    private FacePaint pattern = FacePaint.EMPTY;
    private PotteryPreview.Model preview;
    private String dye;
    private Button undoButton;

    public PaintingScreen(PaintingMenu menu, Inventory inventory, Component title) {
        //? if >=26.1 {
        super(menu, inventory, title, WIDTH, HEIGHT);
        //?} else {
        /*super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        *///?}
        titleLabelX = 33;
        titleLabelY = 10;
    }

    @Override
    protected void init() {
        super.init();
        button(94, HEIGHT-26, 48, label("erase"), () -> selected = FacePaint.ERASE);
        undoButton = button(145, HEIGHT-26, 44, Component.translatable("gui.primalpottery.template.undo"),
                () -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, PaintingMenu.UNDO));
        undoButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(label("undo_cost")));
        button(192, HEIGHT-26, 46, Component.translatable("gui.done"), this::onClose);
    }

    private Button button(int x, int y, int width, Component text, Runnable click) {
        return addRenderableWidget(Button.builder(text, b -> click.run()).bounds(leftPos+x, topPos+y, width, 18).build());
    }

    private static net.minecraft.network.chat.MutableComponent label(String key, Object... args) {
        return Component.translatable("gui.primalpottery.paint." + key, args);
    }

    //? if >=26.1 {
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF392F29, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float tick) {
        panel(graphics);
        super.extractRenderState(graphics, mx, my, tick);
        hover(graphics, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        return start(event.x(), event.y(), event.button()) || super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return drag(event.x(), event.y(), event.button(), dx, dy) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (endTurn(event.button())) return true;
        lastCell = -1;
        return super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    protected void renderLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF392F29, false);
    }

    @Override
    protected void renderBg(GuiGraphicsExtractor graphics, float tick, int mx, int my) {
        panel(graphics);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mx, int my, float tick) {
        super.render(graphics, mx, my, tick);
        renderTooltip(graphics, mx, my);
        hover(graphics, mx, my);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return start(x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return drag(x, y, button, dx, dy) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (endTurn(button)) return true;
        lastCell = -1;
        return super.mouseReleased(x, y, button);
    }
    *///?}

    private void panel(GuiGraphicsExtractor graphics) {
        undoButton.active = menu.canUndo();
        ItemStack pot = menu.getSlot(0).getItem();
        if (!ItemStack.isSameItemSameComponents(pot, cached)) {
            cached = pot.copy();
            Pottery pottery = PotteryItem.read(pot);
            int nextColumns = pot.isEmpty() ? FacePaint.SIDE : pottery.paintColumns();
            if (columns != nextColumns) tilt = pottery.isPlate() ? 65 : 30;
            columns = nextColumns;
            pattern = pot.isEmpty() ? FacePaint.EMPTY : pottery.paint();
            preview = pot.isEmpty() ? null : PotteryPreview.rotatablePot(pottery, PREVIEW_WIDTH, PREVIEW_HEIGHT, tilt);
            dye = PotteryItem.dye(pot);
        }
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x+WIDTH, y+HEIGHT, 0xFF393330);
        graphics.fill(x+1, y+1, x+WIDTH-2, y+HEIGHT-2, 0xFFF4EFEB);
        graphics.fill(x+3, y+3, x+WIDTH-3, y+HEIGHT-3, 0xFFC9C3BE);
        for (Slot slot : menu.slots) {
            graphics.fill(x+slot.x-1, y+slot.y-1, x+slot.x+17, y+slot.y+17, 0xFF665A51);
            graphics.fill(x+slot.x, y+slot.y, x+slot.x+16, y+slot.y+16, 0xFF9B9087);
        }
        int clay = dye == null ? 0xFF92583E : 0xFF000000 | Sprites.dyeTint(dye);
        int gridLeft = x + gridX(), gridTop = y + GRID_Y;
        graphics.fill(gridLeft-1, gridTop-1, gridLeft+columns*PIXEL+1, gridTop+FacePaint.SIDE*PIXEL+1, 0xFF594236);
        for (int row = 0; row < FacePaint.SIDE; row++) {
            for (int column = 0; column < columns; column++) {
                int color = pattern.color(paintCell(column, row));
                int px = gridLeft + column*PIXEL, py = gridTop + row*PIXEL;
                graphics.fill(px, py, px+PIXEL-1, py+PIXEL-1, color < 0 ? clay : 0xFF000000 | PaintColors.rgb(color));
            }
        }
        if (columns < FacePaint.SIDE) {
            graphics.text(font, label("center"), gridLeft+columns*PIXEL+4, gridTop, 0xFF51473D, false);
            graphics.text(font, label("rim"), gridLeft+columns*PIXEL+4, gridTop+FacePaint.SIDE*PIXEL-font.lineHeight, 0xFF51473D, false);
        }
        int previewX = x+PREVIEW_X, previewY = y+PREVIEW_Y;
        graphics.fillGradient(previewX, previewY, previewX+PREVIEW_WIDTH, previewY+PREVIEW_HEIGHT, 0xFF704B3F, 0xFFA67859);
        if (preview != null) {
            PotteryPreview.drawModel(graphics, preview, dye, yaw, previewX, previewY, previewX+PREVIEW_WIDTH, previewY+PREVIEW_HEIGHT);
        } else {
            graphics.text(font, label("hold"), x+119, y+51, 0xFFFFFFFF, false);
            graphics.text(font, label("reopen"), x+119, y+63, 0xFFFFFFFF, false);
        }
        for (int color = 0; color < FacePaint.COLORS; color++) {
            int px = x+TANK_X+STRIDE*color, py = y+TANK_Y;
            graphics.fill(px, py, px+SWATCH_SIZE, py+SWATCH_SIZE, selected == color ? 0xFFFFFFFF : 0xFF695E56);
            graphics.fill(px+1, py+1, px+SWATCH_SIZE-1, py+SWATCH_SIZE-1, 0xFF000000 | PaintColors.rgb(color));
            int gaugeY = py+SWATCH_SIZE+1;
            graphics.fill(px, gaugeY, px+SWATCH_SIZE, gaugeY+2, 0xFF40352D);
            int fill = Math.ceilDiv(menu.volume(color)*SWATCH_SIZE, 100);
            if (fill > 0) {
                graphics.fill(px, gaugeY, px+fill, gaugeY+2, 0xFFF3DEC1);
            }
            drawCount(graphics, "+" + menu.dyeCount(color), px, y+COUNT_Y);
        }
        Component tool = selected == FacePaint.ERASE ? label("erase") : colorName(selected);
        graphics.text(font, tool, x+10, y+HEIGHT-28, 0xFF392F29, false);
        if (selected >= 0) {
            graphics.text(font, label("volume", menu.volume(selected)), x+10, y+HEIGHT-16, 0xFF51473D, false);
        }
    }

    private void drawCount(GuiGraphicsExtractor graphics, String count, int x, int y) {
        int width = font.width(count);
        float scale = Math.min(2f/3f, (float) SWATCH_SIZE / width);
        float left = x + (SWATCH_SIZE - width*scale)/2;
        var pose = graphics.pose();
        //? if >=26.1 {
        pose.pushMatrix();
        pose.translate(left, y);
        pose.scale(scale, scale);
        //?} else {
        /*pose.pushPose();
        pose.translate(left, y, 0);
        pose.scale(scale, scale, 1);
        *///?}
        graphics.text(font, count, 0, 0, 0xFF574C43, false);
        //? if >=26.1 {
        pose.popMatrix();
        //?} else
        //pose.popPose();
    }

    private int tankAt(double x, double y) {
        int dx = (int)Math.floor(x-leftPos-TANK_X);
        int dy = (int)Math.floor(y-topPos-TANK_Y);
        if (dx < 0 || dy < 0 || dy >= COUNT_Y-TANK_Y+6 || dx/STRIDE >= FacePaint.COLORS) return -1;
        return dx%STRIDE < SWATCH_SIZE ? dx/STRIDE : -1;
    }

    private void hover(GuiGraphicsExtractor graphics, int mx, int my) {
        int color = tankAt(mx, my);
        if (color < 0) return;
        var lines = new java.util.ArrayList<Component>();
        lines.add(colorName(color));
        lines.add(label("volume", menu.volume(color)));
        lines.add(label("stock", menu.dyeCount(color)));
        lines.add(menu.available(color) ? label("refill") : label("missing").withStyle(ChatFormatting.RED));
        //? if >=26.1 {
        graphics.setComponentTooltipForNextFrame(font, lines, mx, my);
        //?} else
        //graphics.renderComponentTooltip(font, lines, mx, my);
    }

    private int gridX() {
        return GRID_X + (FacePaint.SIDE - columns)*PIXEL/2;
    }

    private int paintCell(int column, int row) {
        // A plate's existing 64 pixels are stored one radial column at a time.
        return columns == FacePaint.SIDE ? row*FacePaint.SIDE + column : column*FacePaint.SIDE + row;
    }

    private int cellAt(double x, double y) {
        int dx = (int)Math.floor(x-leftPos-gridX()), dy = (int)Math.floor(y-topPos-GRID_Y);
        return dx >= 0 && dy >= 0 && dx < columns*PIXEL && dy < FacePaint.SIDE*PIXEL
                ? paintCell(dx/PIXEL, dy/PIXEL) : -1;
    }

    private static Component colorName(int color) {
        return Component.translatable("item.minecraft." + DyeColor.byId(color).getName() + "_dye");
    }

    private boolean start(double x, double y, int button) {
        if (turning) return true;
        lastCell = -1;
        double px = x-leftPos-PREVIEW_X, py = y-topPos-PREVIEW_Y;
        if (button == 0 && preview != null && px >= 0 && px < PREVIEW_WIDTH && py >= 0 && py < PREVIEW_HEIGHT) {
            turning = true;
            return true;
        }
        int color = tankAt(x, y);
        if (button == 0 && color >= 0) {
            selected = color;
            return true;
        }
        int cell = cellAt(x,y);
        if (cell < 0 || button > 1) return false;
        lastCell = cell;
        stroke(cell, button);
        return true;
    }

    private boolean endTurn(int button) {
        if (!turning || button != 0) return false;
        turning = false;
        return true;
    }

    private boolean drag(double x, double y, int button, double deltaX, double deltaY) {
        if (turning && button == 0) {
            yaw = (yaw + (float) deltaX * 2) % 360;
            tilt = Math.clamp(tilt + (float) deltaY, -90F, 90F);
            if (preview != null) preview = preview.withTilt(tilt);
            return true;
        }
        if (lastCell < 0 || button > 1) return false;
        int cell = cellAt(x,y);
        if (cell < 0) {
            lastCell = -1;
            return true;
        }
        int ax = lastCell%16, ay = lastCell/16;
        int dx = cell%16-ax, dy = cell/16-ay;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 1; i <= steps; i++) {
            int col = ax + Math.round((float)dx*i/steps);
            int row = ay + Math.round((float)dy*i/steps);
            stroke(row*16+col, button);
        }
        lastCell = cell;
        return true;
    }

    private void stroke(int cell, int button) {
        int color = button == 1 ? FacePaint.ERASE : selected;
        if (!menu.getSlot(0).hasItem() || color >= 0 && !menu.available(color)) return;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, PaintingMenu.stroke(cell, color));
    }
}
