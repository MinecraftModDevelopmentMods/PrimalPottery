package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.PotteryBlockItem;
import net.modcrafters.minecraft.primalpottery.legacy.VesselChannel;
import net.modcrafters.minecraft.primalpottery.legacy.VesselInteractions;
import net.modcrafters.minecraft.primalpottery.legacy.VesselData;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.vessel.VesselPreviewFrame;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;

public final class VesselScreen extends GuiScreen {
    private final EnumHand hand;
    private final BlockPos pos;
    private final int slot;
    private final ItemStack preview, detachedLid;
    private final VesselPreviewFrame frame;
    private int left, top;
    private VesselScreen(EnumHand hand, BlockPos pos, int slot, ItemStack stack) {
        this.hand = hand;
        this.pos = pos;
        this.slot = slot;
        preview = stack.copy();
        preview.setCount(1);
        frame = VesselModels.frame(preview);
        detachedLid = !VesselData.planted(stack) && PaintedPotEntity.fromStack(stack).cover() != null
                ? VesselModels.detachedLid(stack) : ItemStack.EMPTY;
    }
    public static void open(EnumHand hand, BlockPos pos, int slot, ItemStack stack) {
        Minecraft.getMinecraft().displayGuiScreen(new VesselScreen(hand, pos, slot, stack));
    }
    public static void openHeld(EnumHand hand, ItemStack stack) {
        Minecraft client = Minecraft.getMinecraft();
        RayTraceResult hit = client.objectMouseOver;
        // Minecraft also calls item-in-air use after an occupied slot rejects placement.
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
                && PotteryBlockItem.existingAt(client.world, hit.getBlockPos(), hit.sideHit) != null) return;
        open(hand, null, -1, stack);
    }
    /** These two screen-owned copies share one camera so their sizes and positions match. */
    static boolean isPreviewStack(ItemStack stack) {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (!(screen instanceof VesselScreen)) return false;
        VesselScreen vessel = (VesselScreen) screen;
        return stack == vessel.preview || stack == vessel.detachedLid;
    }
    private String label() {
        return I18n.format(VesselData.lid(preview) ? "gui.primalpottery.lid.remove" : "gui.primalpottery.lid.put_on");
    }
    private void toggle() {
        boolean closed = !VesselData.lid(preview);
        if (closed) VesselData.data(preview).setBoolean("lid", true);
        else VesselData.data(preview).removeTag("lid");
        VesselChannel.send(hand, pos, slot, closed);
    }
    @Override public boolean doesGuiPauseGame() { return false; }
    @Override public void initGui() {
        left = (width - 176) / 2;
        top = (height - 172) / 2;
        GuiButton button = addButton(new GuiButton(0, left + 8, top + 144, 160, 20, label()));
        button.enabled = !VesselData.planted(preview) && (VesselData.lid(preview) || PaintedPotEntity.fromStack(preview).cover() != null);
    }
    @Override public void mouseClicked(int x, int y, int button) throws java.io.IOException {
        super.mouseClicked(x, y, button);
    }
    @Override protected void actionPerformed(GuiButton button) {
        toggle();
        button.displayString = label();
    }
    @Override public void drawScreen(int mouseX, int mouseY, float partialTick) {
        drawDefaultBackground();
        drawRect(left, top, left + 176, top + 172, 0xff514b46);
        drawRect(left + 2, top + 2, left + 174, top + 170, 0xffcbc6be);
        drawGradientRect(left + 8, top + 23, left + 168, top + 124, 0xff744b3b, 0xffa56f50);
        String title = I18n.format("tile.primalpottery.pottery.name");
        fontRenderer.drawString(title, left + 88 - fontRenderer.getStringWidth(title) / 2, top + 8, 0x302a27);
        String contents = VesselInteractions.contentsLabel(preview);
        fontRenderer.drawString(contents, left + 88 - fontRenderer.getStringWidth(contents) / 2, top + 132, 0x302a27);
        boolean beside = !VesselData.lid(preview) && !detachedLid.isEmpty();
        drawPot(preview, left + frame.x(beside, false), top + frame.y());
        if (beside) drawPot(detachedLid, left + frame.x(true, true), top + frame.y());
        super.drawScreen(mouseX, mouseY, partialTick);
    }

    private void drawPot(ItemStack stack, float x, float y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 40);
        GlStateManager.scale(frame.scale(), frame.scale(), 1);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
