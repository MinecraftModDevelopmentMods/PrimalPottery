package potterycheck;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.modcrafters.minecraft.primalpottery.legacy.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.legacy.VesselData;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;

final class InventoryIconCheck {
    private static final int BACKGROUND = 0xff8b8b8b;
    private static final int CELL = 32;

    static void verify(Minecraft client) throws IOException {
        ItemStack tall = new ItemStack(PrimalPotteryForge.POT);
        ForgeStackProfiles.INSTANCE.write(tall, Pottery.jug().withHeight(16));
        tall.getTagCompound().setString("dye", "lime");
        ItemStack wide = new ItemStack(PrimalPotteryForge.RAW);
        ForgeStackProfiles.INSTANCE.write(wide, new Pottery(Pottery.Size.LARGE,
                Arrays.asList(new PotteryDisc(1, 16), new PotteryDisc(1, 16, 14))));
        ItemStack closed = VesselGameplay.water.copy();
        VesselData.data(closed).setBoolean("lid", true);
        ItemStack[] pots = { tall, wide, closed, VesselGameplay.planter };

        client.entityRenderer.setupOverlayRendering();
        RenderHelper.disableStandardItemLighting();
        Gui.drawRect(0, 0, pots.length * CELL, CELL, 0xffc6c6c6);
        for (int i = 0; i < pots.length; i++) {
            int x = i * CELL + 8;
            Gui.drawRect(x - 1, 7, x + 17, 25, 0xffffffff);
            Gui.drawRect(x - 1, 7, x + 16, 24, 0xff373737);
            Gui.drawRect(x, 8, x + 16, 24, BACKGROUND);
        }
        BufferedImage empty = ScreenShotHelper.createScreenshot(client.displayWidth, client.displayHeight, client.getFramebuffer());
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < pots.length; i++) {
            client.getRenderItem().renderItemAndEffectIntoGUI(pots[i], i * CELL + 8, 8);
        }
        RenderHelper.disableStandardItemLighting();
        BufferedImage image = ScreenShotHelper.createScreenshot(client.displayWidth, client.displayHeight, client.getFramebuffer());
        int scale = new ScaledResolution(client).getScaleFactor();
        ImageIO.write(image.getSubimage(0, 0, pots.length * CELL * scale, CELL * scale), "png",
                new File("screenshots/inventory-icons.png"));
        for (int i = 0; i < pots.length; i++) {
            Rectangle bounds = new Rectangle();
            for (int y = 0; y < CELL * scale; y++) {
                for (int x = 0; x < CELL * scale; x++) {
                    int screenX = i * CELL * scale + x;
                    if (image.getRGB(screenX, y) != empty.getRGB(screenX, y)) {
                        Rectangle pixel = new Rectangle(x, y, 1, 1);
                        bounds = bounds.isEmpty() ? pixel : bounds.union(pixel);
                    }
                }
            }
            // The slot starts at (8,8) in each cell. Its inner 14 pixels leave a margin on every side.
            Rectangle interior = new Rectangle(9 * scale, 9 * scale, 14 * scale, 14 * scale);
            if (bounds.isEmpty() || !interior.contains(bounds)) {
                throw new AssertionError("Pottery icon " + i + " drew " + bounds + " outside " + interior);
            }
        }
        System.out.println("POTTERY VERIFIED inventory slot margins for dyed jug, raw platter, lidded vessel and tree planter");
    }
}
