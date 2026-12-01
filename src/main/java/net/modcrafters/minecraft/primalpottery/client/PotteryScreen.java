package net.modcrafters.minecraft.primalpottery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.network.LidSync;
import net.modcrafters.minecraft.primalpottery.network.PlacedLidSync;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import org.jspecify.annotations.Nullable;
//? if >=26.1
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if <26.1
//import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What a held pot contains, and a button that puts or takes its lid. */
public final class PotteryScreen extends Screen {
    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 172;
    private static final int PREVIEW_WIDTH = IMAGE_WIDTH - 24;
    private static final int PREVIEW_HEIGHT = 96;

    private final boolean mainHand;
    private final @Nullable BlockPos placed;
    private final int slot;
    private final Pottery pottery;
    private final VesselContents contents;
    private final @Nullable String dye;
    private boolean closed;
    private boolean planted;
    private PotteryPreview.Model preview;
    private PotteryItemMesh.@Nullable FluidLayer fluid;
    private Component contentsLine;
    private Button lidButton;
    private int left;
    private int top;

    public PotteryScreen(boolean mainHand, Pottery pottery, VesselContents contents, boolean closed, @Nullable String dye) {
        this(mainHand, null, 0, pottery, contents, closed, dye);
    }

    public PotteryScreen(BlockPos pos, int slot, Pottery pottery, VesselContents contents, boolean closed, @Nullable String dye) {
        this(false, pos, slot, pottery, contents, closed, dye);
    }

    private PotteryScreen(
            boolean mainHand, @Nullable BlockPos placed, int slot, Pottery pottery, VesselContents contents, boolean closed, @Nullable String dye
    ) {
        //? if >=26.1 {
        super(Minecraft.getInstance(), Minecraft.getInstance().font, Component.translatable("block.primalpottery.pottery"));
        //?} else
        //super(Component.translatable("block.primalpottery.pottery"));
        this.mainHand = mainHand;
        this.placed = placed == null ? null : placed.immutable();
        this.slot = slot;
        this.pottery = pottery;
        this.contents = contents;
        this.dye = dye;
        this.closed = closed;
    }

    public static void open(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        PotteryScreen screen = new PotteryScreen(
                hand == InteractionHand.MAIN_HAND,
                PotteryItem.read(stack),
                PotteryItem.contents(stack),
                PotteryItem.lid(stack),
                PotteryItem.dye(stack)
        );
        screen.planted = PotteryItem.planter(stack) != null;
        show(screen);
    }

    public static void open(Level level, BlockPos pos, int slot) {
        if (slot < 0 || slot >= PotteryBlockEntity.SLOTS) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery)) {
            return;
        }
        Pottery pot = pottery.get(slot);
        if (pot == null) {
            return;
        }
        PotteryScreen screen = new PotteryScreen(pos, slot, pot, pottery.contents(slot), pottery.lid(slot), pottery.dye(slot));
        screen.planted = pottery.planter(slot) != null;
        show(screen);
    }

    private static void show(PotteryScreen screen) {
        //? if >=26.1 {
        Minecraft.getInstance().setScreenAndShow(screen);
        //?} else
        //Minecraft.getInstance().setScreen(screen);
    }

    @Override
    protected void init() {
        this.left = (this.width - IMAGE_WIDTH) / 2;
        this.top = (this.height - IMAGE_HEIGHT) / 2;
        this.lidButton = this.addRenderableWidget(Button.builder(this.label(), button -> this.pressLid())
                .bounds(this.left + 8, this.top + IMAGE_HEIGHT - 28, IMAGE_WIDTH - 16, 20)
                .build());
        this.lidButton.active = !this.planted && (this.closed || this.pottery.cover() != null);
        Pottery.Info info = this.pottery.classify();
        this.contentsLine = info.type().isVessel() ? Component.translatable("gui.primalpottery.lid.contents",
                this.contents.isEmpty() ? Component.translatable("gui.primalpottery.lid.empty") : PotteryItem.fluidName(this.contents.fluid()),
                this.contents.amount(), info.volume()) : Component.translatable("pottery.primalpottery.type.lump");
        this.updatePreview();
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

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.paint(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.drawContents(graphics);
    }
    //?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.drawContents(graphics);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.paint(graphics);
    }
    *///?}

    private void pressLid() {
        this.closed = !this.closed;
        this.lidButton.setMessage(this.label());
        this.updatePreview();
        this.send(this.closed);
    }

    private void updatePreview() {
        this.preview = PotteryPreview.model(this.pottery.discs(), PREVIEW_WIDTH, PREVIEW_HEIGHT,
                this.planted ? null : this.pottery.cover(), this.closed);
        this.fluid = PotteryItemMesh.fluid(this.pottery, this.contents, this.closed);
    }

    private void send(boolean closed) {
        if (this.placed != null) {
            PlacedLidSync.send(this.placed, this.slot, closed);
            return;
        }
        LidSync.send(this.mainHand, closed);
    }

    private Component label() {
        return Component.translatable(this.closed ? "gui.primalpottery.lid.remove" : "gui.primalpottery.lid.put_on");
    }

    private void paint(GuiGraphicsExtractor graphics) {
        int x = this.left;
        int y = this.top;
        int right = x + IMAGE_WIDTH;
        int bottom = y + IMAGE_HEIGHT;
        graphics.fill(x + 2, y + 3, right + 2, bottom + 2, 0x70000000);
        graphics.fill(x + 1, y, right - 1, bottom, 0xFF221F20);
        graphics.fill(x, y + 1, right, bottom - 1, 0xFF221F20);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF605B59);
        graphics.fill(x + 1, y + 1, right - 3, bottom - 3, 0xFFF4EFEB);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFC9C3BE);
        graphics.fill(x + 7, y + 22, right - 7, y + 126, 0xFFE9E3DA);
        graphics.fill(x + 7, y + 22, right - 8, y + 125, 0xFF554036);
        graphics.fillGradient(x + 9, y + 24, right - 9, y + 124, 0xFF754C3C, 0xFFA46F52);
    }

    private void drawContents(GuiGraphicsExtractor graphics) {
        int center = this.left + IMAGE_WIDTH / 2;
        graphics.text(this.font, this.title, center - this.font.width(this.title) / 2, this.top + 8, 0xFF302A27, false);
        graphics.text(this.font, this.contentsLine, center - this.font.width(this.contentsLine) / 2, this.top + 131, 0xFF302A27, false);
        int x = this.left + 12;
        int y = this.top + 26;
        PotteryPreview.drawModel(graphics, this.preview, this.fluid, this.dye, 0, x, y, x + PREVIEW_WIDTH, y + PREVIEW_HEIGHT);
    }
}
