package net.modcrafters.minecraft.primalpottery.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.modcrafters.minecraft.primalpottery.Ids;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.TemplateItem;
import net.modcrafters.minecraft.primalpottery.network.TemplateSync;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryType;
//? if >=26.1
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.1
import net.minecraft.client.input.MouseButtonEvent;
//? if <26.1
//import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The pottery template: drag the profile, then read what kind of pot it is. */
public final class TemplateScreen extends Screen {
    private static final Identifier TEXTURE = Ids.of("textures/gui/template_editor.png");
    private static final int IMAGE_WIDTH = 248;
    private static final int IMAGE_HEIGHT = 206;
    private static final int CENTER = 67;
    private static final int BASE = 122;
    private static final int CLAY_HEIGHT = 84;
    private static final int PREVIEW_X = 135;
    private static final int PREVIEW_Y = 22;
    private static final int PREVIEW_WIDTH = 104;
    private static final int PREVIEW_HEIGHT = 112;

    private final ItemStack templateIcon;
    private final ItemStack blueprintIcon;
    private final boolean mainHand;
    private final Pottery.Size size;
    private final List<PotteryDisc> discs;
    private final Deque<List<PotteryDisc>> undo = new ArrayDeque<>();
    private boolean hollow;
    private int lastRow = -1;
    private double lastX;
    private double lastY;
    private int[] rowEdges;
    private Pottery heightSource;
    private double clayHeight;
    private Button shorterButton;
    private Button tallerButton;
    private int dragButton = -1;
    private boolean turning;
    private float yaw = 25;
    private float tilt = 35;
    private DoubleUnaryOperator outside;
    private DoubleUnaryOperator cavity;
    private Pottery.Info info;
    private PotteryPreview.Placement preview;
    private Button shapeButton;
    private Button hollowButton;
    private Button undoButton;
    private int left;
    private int top;

    private TemplateScreen(boolean mainHand, Pottery pottery) {
        //? if >=26.1 {
        super(Minecraft.getInstance(), Minecraft.getInstance().font, title(pottery.size()));
        //?} else
        //super(title(pottery.size()));
        boolean large = pottery.size() == Pottery.Size.LARGE;
        this.templateIcon = new ItemStack(large ? ModItems.LARGE_RAW_TEMPLATE : ModItems.RAW_TEMPLATE);
        this.blueprintIcon = new ItemStack(large ? ModItems.LARGE_BLUEPRINT : ModItems.BLUEPRINT);
        this.mainHand = mainHand;
        this.size = pottery.size();
        this.discs = new ArrayList<>(pottery.discs());
        this.rebuildClay();
    }

    private static Component label(String key) {
        return Component.translatable("gui.primalpottery.template." + key);
    }

    private static Component title(Pottery.Size size) {
        return label(size == Pottery.Size.LARGE ? "large" : "small");
    }

    public static void open(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        TemplateScreen screen = new TemplateScreen(hand == InteractionHand.MAIN_HAND, TemplateItem.profile(stack));
        //? if >=26.1 {
        Minecraft.getInstance().setScreenAndShow(screen);
        //?} else
        //Minecraft.getInstance().setScreen(screen);
    }

    @Override
    protected void init() {
        this.layout();
        this.shapeButton = this.button("shape", 9, 146, 45, () -> this.setHollow(false));
        this.hollowButton = this.button("hollow", 55, 146, 48, () -> this.setHollow(true));
        this.shorterButton = this.button("shorter", 106, 146, 16, () -> this.changeHeight(-1));
        this.tallerButton = this.button("taller", 177, 146, 16, () -> this.changeHeight(1));
        this.updateHeightButtons();
        this.undoButton = this.button("undo", 196, 146, 43, this::undoStroke);
        this.button("stamp", 146, 181, 93, () -> {
            TemplateSync.send(this.mainHand, this.discs);
            this.onClose();
        });
        this.setHollow(this.hollow);
        this.undoButton.active = !this.undo.isEmpty();
    }

    private Button button(String key, int x, int y, int width, Runnable press) {
        return this.addRenderableWidget(Button.builder(label(key), button -> press.run())
                .bounds(this.left + x, this.top + y, width, 18).build());
    }

    private void setHollow(boolean hollow) {
        this.hollow = hollow;
        this.shapeButton.setMessage(label("shape").copy().withStyle(hollow ? ChatFormatting.WHITE : ChatFormatting.YELLOW));
        this.hollowButton.setMessage(label("hollow").copy().withStyle(hollow ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
    }

    private void updateHeightButtons() {
        if (this.shorterButton != null) {
            this.shorterButton.active = this.clayHeight > 1;
            this.tallerButton.active = this.clayHeight < this.size.units;
        }
    }

    private void rememberStroke() {
        if (this.undo.size() == 32) {
            this.undo.removeFirst();
        }
        this.undo.addLast(List.copyOf(this.discs));
        this.undoButton.active = true;
    }

    private void changeHeight(int step) {
        this.rememberStroke();
        if (this.heightSource == null) {
            this.heightSource = new Pottery(this.size, this.discs);
        }
        int height = step < 0 ? (int) Math.ceil(this.clayHeight) - 1 : (int) Math.floor(this.clayHeight) + 1;
        Pottery resized = this.heightSource.height() == height ? this.heightSource : this.heightSource.withHeight(height);
        this.discs.clear();
        this.discs.addAll(resized.discs());
        this.rebuildClay();
    }

    private void undoStroke() {
        if (!this.undo.isEmpty()) {
            this.discs.clear();
            this.discs.addAll(this.undo.removeLast());
            this.heightSource = null;
            this.rebuildClay();
        }
        this.undoButton.active = !this.undo.isEmpty();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=26.1 {
    @Override
    public boolean isInGameUi() {
        return true;
    }
    //?}

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.layout();
        this.paint(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.drawPreview(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.beginDrag(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.drag(event.x(), event.y(), event.button(), dx, dy)) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return this.endDrag(event.button()) || super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.layout();
        super.render(graphics, mouseX, mouseY, partialTick);
        this.drawPreview(graphics);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.paint(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.beginDrag(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (this.drag(mouseX, mouseY, button, dx, dy)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return this.endDrag(button) || super.mouseReleased(mouseX, mouseY, button);
    }
    *///?}

    private void drawPreview(GuiGraphicsExtractor graphics) {
        int x = this.left + PREVIEW_X;
        int y = this.top + PREVIEW_Y;
        PotteryPreview.Model frame = this.preview.frame(PREVIEW_WIDTH, PREVIEW_HEIGHT, this.tilt);
        PotteryPreview.drawModel(graphics, frame, null, this.yaw, x, y, x + PREVIEW_WIDTH, y + PREVIEW_HEIGHT);
    }

    private void rebuildClay() {
        this.rowEdges = new int[this.discs.size() + 1];
        double height = 0;
        this.rowEdges[this.discs.size()] = BASE;
        for (int i = this.discs.size() - 1; i >= 0; i--) {
            height += this.discs.get(i).height();
            this.rowEdges[i] = BASE - (int) Math.round(height * this.pixelsPerUnit());
        }
        this.clayHeight = height;
        this.updateHeightButtons();
        Pottery.sealTemplate(this.discs);
        Pottery pottery = new Pottery(this.size, this.discs);
        this.outside = Mesh.silhouette(this.discs, false);
        this.cavity = Mesh.silhouette(this.discs, true);
        this.info = pottery.classify();
        this.preview = PotteryPreview.placement(pottery);
    }

    private double pixelsPerUnit() {
        return (double) CLAY_HEIGHT / this.size.units;
    }

    private int rowAt(double localY) {
        for (int i = 0; i < this.discs.size(); i++) {
            if (localY >= this.rowEdges[i] && localY < this.rowEdges[i + 1]) {
                return i;
            }
        }
        return -1;
    }

    private void paint(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.blitPanel(graphics);
        int cx = this.left + CENTER;
        double scale = this.pixelsPerUnit();
        int hovered = Math.abs(mouseX - cx) <= CLAY_HEIGHT / 2 + 1 && !this.turning
                ? this.rowAt(mouseY - this.top) : -1;
        boolean insideTool = this.hollow || this.dragButton == InputConstants.MOUSE_BUTTON_RIGHT;
        for (int i = 0; i < this.discs.size(); i++) {
            boolean lit = i == hovered;
            for (int y = this.rowEdges[i]; y < this.rowEdges[i + 1]; y++) {
                double height = (BASE - y - 0.5) / scale;
                int r = (int) Math.round(this.outside.applyAsDouble(height) * scale);
                int py = this.top + y;
                graphics.fill(cx - r, py, cx + r, py + 1, lit ? 0xFFD59B62 : 0xFF955D49);
                graphics.fill(cx - r * 3 / 4, py, cx + r / 2, py + 1, lit ? 0xFFEFB87A : 0xFFC48564);
                graphics.fill(cx - r / 3, py, cx + r / 5, py + 1, lit ? 0xFFFFD99B : 0xFFD79773);
                if (insideTool || y == this.rowEdges[0]) {
                    int hole = (int) Math.round(this.cavity.applyAsDouble(height) * scale);
                    if (hole > 0) {
                        graphics.fill(cx - hole, py, cx + hole, py + 1, lit ? 0xFF986943 : 0xFF684537);
                    }
                }
            }
        }
        //? if >=26.1 {
        graphics.item(this.templateIcon, this.left + 8, this.top + 3);
        graphics.item(this.blueprintIcon, this.left + 8, this.top + 182);
        //?} else {
        /*graphics.renderItem(this.templateIcon, this.left + 8, this.top + 3);
        graphics.renderItem(this.blueprintIcon, this.left + 8, this.top + 182);
        *///?}
        graphics.text(this.font, this.title, this.left + 28, this.top + 8, 0xFF403C37, false);
        Component place = label(this.size == Pottery.Size.LARGE ? "large_place" : "small_place");
        graphics.text(this.font, place, this.left + PREVIEW_X + PREVIEW_WIDTH / 2 - this.font.width(place) / 2, this.top + 136, 0xFF403C37, false);
        String height = this.clayHeight == Math.rint(this.clayHeight) ? Integer.toString((int) this.clayHeight)
                : java.text.NumberFormat.getNumberInstance().format(this.clayHeight);
        Component heightLabel = Component.translatable("gui.primalpottery.template.height", height);
        graphics.text(this.font, heightLabel, this.left + 150 - this.font.width(heightLabel) / 2, this.top + 151, 0xFF403C37, false);
        String hint = this.turning || this.overPreview(mouseX, mouseY) ? "turn_hint" : (insideTool ? "hollow_hint" : "shape_hint");
        graphics.text(this.font, label(hint), this.left + 9, this.top + 167, 0xFF403C37, false);
        PotteryType type = this.info.type();
        Component kind = type.isServingDish() || type.isVessel() ? Component.translatable(type.shapeKey()) : Component.literal(type.label());
        graphics.text(this.font, kind, this.left + 28, this.top + 181, 0xFF403C37, false);
        if (!type.isServingDish()) {
            Component capacity = Component.translatable("gui.primalpottery.template.volume", this.info.volume());
            graphics.text(this.font, capacity, this.left + 28, this.top + 192, 0xFF51473D, false);
        }
    }

    private boolean overPreview(double x, double y) {
        double px = x - this.left - PREVIEW_X;
        double py = y - this.top - PREVIEW_Y;
        return px >= 0 && px < PREVIEW_WIDTH && py >= 0 && py < PREVIEW_HEIGHT;
    }

    private boolean beginDrag(double x, double y, int button) {
        if (this.dragButton != -1 || (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT)) {
            return false;
        }
        if (this.overPreview(x, y) && button == InputConstants.MOUSE_BUTTON_LEFT) {
            this.turning = true;
        } else if (!this.sculpt(x, y, button, true)) {
            return false;
        }
        this.dragButton = button;
        return true;
    }

    private boolean drag(double x, double y, int button, double dx, double dy) {
        if (this.dragButton != button) {
            return false;
        }
        if (this.turning) {
            this.yaw = (this.yaw + (float) dx * 2) % 360;
            this.tilt = Math.clamp(this.tilt + (float) dy, 10F, 75F);
        } else {
            this.sculpt(x, y, button, false);
        }
        return true;
    }

    private boolean endDrag(int button) {
        if (button != this.dragButton) {
            return false;
        }
        this.dragButton = -1;
        this.turning = false;
        return true;
    }

    private boolean sculpt(double mouseX, double mouseY, int button, boolean begin) {
        double x = mouseX - this.left - CENTER;
        double y = mouseY - this.top;
        int row = this.rowAt(y);
        if (row < 0 || (begin && Math.abs(x) > CLAY_HEIGHT / 2.0 + 1)) {
            return false;
        }
        if (begin) {
            this.rememberStroke();
            this.lastRow = row;
            this.lastX = x;
            this.lastY = y;
        }
        int direction = Integer.compare(row, this.lastRow);
        int first = direction == 0 ? row : this.lastRow + direction;
        boolean inside = this.hollow || button == InputConstants.MOUSE_BUTTON_RIGHT;
        boolean changed = false;
        for (int index = first; ; index += direction) {
            double strokeX = x;
            if (index != row) {
                // Follow the pointer's straight line even across the center or unequal-height rings.
                double rowY = (this.rowEdges[index] + this.rowEdges[index + 1]) / 2.0;
                strokeX = this.lastX + (x - this.lastX) * (rowY - this.lastY) / (y - this.lastY);
            }
            double value = Math.min(this.size.radius(), Math.abs(strokeX) / this.pixelsPerUnit());
            PotteryDisc old = this.discs.get(index);
            double outer = inside ? old.radius() : Math.max(1, value);
            double inner = inside ? value : old.innerRadius();
            if (outer != old.radius() || inner != old.innerRadius()) {
                this.discs.set(index, new PotteryDisc(old.height(), outer, inner));
                changed = true;
            }
            if (index == row) {
                break;
            }
        }
        this.lastRow = row;
        this.lastX = x;
        this.lastY = y;
        if (changed) {
            this.heightSource = null;
            this.rebuildClay();
        }
        return true;
    }

    private void blitPanel(GuiGraphicsExtractor graphics) {
        //? if >=26.1 {
        var texture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
        var sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getSampler(
                com.mojang.renderpearl.api.textures.AddressMode.CLAMP_TO_EDGE,
                com.mojang.renderpearl.api.textures.AddressMode.CLAMP_TO_EDGE,
                com.mojang.renderpearl.api.textures.FilterMode.NEAREST,
                com.mojang.renderpearl.api.textures.FilterMode.NEAREST,
                false
        );
        graphics.blit(
                texture.getTextureView(),
                sampler,
                this.left,
                this.top,
                this.left + IMAGE_WIDTH,
                this.top + IMAGE_HEIGHT,
                0.0F,
                IMAGE_WIDTH / 256.0F,
                0.0F,
                IMAGE_HEIGHT / 256.0F
        );
        //?} else {
        /*var texture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
        texture.setFilter(false, false);
        graphics.blit(TEXTURE, this.left, this.top, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
        *///?}
    }

    private void layout() {
        this.left = (this.width - IMAGE_WIDTH) / 2;
        this.top = (this.height - IMAGE_HEIGHT) / 2;
    }

}
