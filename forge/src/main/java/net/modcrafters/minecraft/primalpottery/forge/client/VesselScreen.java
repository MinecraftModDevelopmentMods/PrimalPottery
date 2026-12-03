package net.modcrafters.minecraft.primalpottery.forge.client;

import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.VesselChannel;
import net.modcrafters.minecraft.primalpottery.forge.VesselInteractions;
import net.modcrafters.minecraft.primalpottery.forge.VesselData;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.vessel.VesselPreviewFrame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class VesselScreen extends Screen {
    private final InteractionHand hand;
    private final BlockPos pos;
    private final int slot;
    private final ItemStack preview, detachedLid;
    private final VesselPreviewFrame frame;
    private int left, top;
    private VesselScreen(InteractionHand hand, BlockPos pos, int slot, ItemStack stack) {
        super(Component.translatable("block.primalpottery.pottery"));
        this.hand = hand;
        this.pos = pos;
        this.slot = slot;
        preview = stack.copy();
        preview.setCount(1);
        frame = VesselModels.frame(preview);
        detachedLid = !VesselData.planted(stack) && PaintedPotEntity.fromStack(stack).cover() != null
                ? VesselModels.detachedLid(stack) : ItemStack.EMPTY;
    }
    public static void open(InteractionHand hand, BlockPos pos, int slot, ItemStack stack) {
        Minecraft.getInstance().setScreen(new VesselScreen(hand, pos, slot, stack));
    }
    static boolean isPreviewStack(ItemStack stack) {
        return Minecraft.getInstance().screen instanceof VesselScreen screen
                && (stack == screen.preview || stack == screen.detachedLid);
    }
    private Component label() {
        return Component.translatable(VesselData.lid(preview) ? "gui.primalpottery.lid.remove" : "gui.primalpottery.lid.put_on");
    }
    private void toggle() {
        boolean closed = !VesselData.lid(preview);
        if (closed) VesselData.data(preview).putBoolean("lid", true);
        else VesselData.data(preview).remove("lid");
        VesselChannel.send(hand, pos, slot, closed);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void init() {
        left = (width - 176) / 2;
        top = (height - 172) / 2;
        Button button = addRenderableWidget(Button.builder(label(), b -> { toggle(); b.setMessage(label()); })
                .bounds(left + 8, top + 144, 160, 20).build());
        button.active = !VesselData.planted(preview) && (VesselData.lid(preview) || PaintedPotEntity.fromStack(preview).cover() != null);
    }
    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        gui.fill(left, top, left + 176, top + 172, 0xff514b46);
        gui.fill(left + 2, top + 2, left + 174, top + 170, 0xffcbc6be);
        gui.fillGradient(left + 8, top + 23, left + 168, top + 124, 0xff744b3b, 0xffa56f50);
        gui.drawString(font, title, left + 88 - font.width(title) / 2, top + 8, 0x302a27, false);
        Component contents = VesselInteractions.contentsLabel(preview);
        gui.drawString(font, contents, left + 88 - font.width(contents) / 2, top + 132, 0x302a27, false);
        boolean beside = !VesselData.lid(preview) && !detachedLid.isEmpty();
        drawPot(gui, preview, left + frame.x(beside, false), top + frame.y());
        if (beside) drawPot(gui, detachedLid, left + frame.x(true, true), top + frame.y());
        super.render(gui, mouseX, mouseY, partialTick);
    }

    private void drawPot(GuiGraphics gui, ItemStack stack, float x, float y) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 40);
        gui.pose().scale(frame.scale(), frame.scale(), 1);
        gui.renderItem(stack, 0, 0);
        gui.pose().popPose();
    }
}
