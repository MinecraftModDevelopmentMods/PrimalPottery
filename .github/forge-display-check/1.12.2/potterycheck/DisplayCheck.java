package potterycheck;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.legacy.ForgePotteryTags;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
// Runs only in the disposable hosted world, with Mesa software rendering.
public final class DisplayCheck {
    private static boolean opening;
    private static boolean placed;
    private static int ticks;
    private static long firstFrame;
    private static long previousFrame;
    private static long referenceStarted;
    private static final ArrayList<Long> frames = new ArrayList<>();
    private static final String WORLD = "painted-pot-display";

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!opening && mc.currentScreen instanceof GuiMainMenu) {
            for (String texture : new String[]{"block/fired_clay", "block/pottery_inks"}) {
                String id = "primalpottery:" + texture;
                if (!id.equals(mc.getTextureMapBlocks().getAtlasSprite(id).getIconName())) {
                    throw new AssertionError("Missing pottery texture " + id);
                }
            }
            opening = true;
            mc.gameSettings.limitFramerate = 30;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.launchIntegratedServer(WORLD, WORLD, new WorldSettings(42, GameType.CREATIVE, false, false, WorldType.FLAT));
            return;
        }
        if (mc.player == null || mc.world == null || ++ticks < 40) return;
        if (!placed) {
            placed = true;
            mc.gameSettings.hideGUI = true;
            mc.getIntegratedServer().addScheduledTask(() -> {
                WorldServer level = mc.getIntegratedServer().getWorld(0);
                install(level);
                mc.getIntegratedServer().getPlayerList().getPlayers().get(0).connection.setPlayerLocation(.5, 85, -18.5, 0, 5);
            });
        }
    }

    private static void install(WorldServer level) {
        BlockPos platform = new BlockPos(0, 84, -19);
        level.setBlockState(platform, Blocks.STONE.getDefaultState());
        StringBuilder pixels = new StringBuilder(256);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) pixels.append((x + y) % 2 == 0 ? 'A' : 'O');
        Pottery model = Pottery.jug().withPaint(FacePaint.read(pixels.toString()));
        ItemStack stack = new ItemStack(PrimalPotteryForge.POT);
        stack.setTagInfo("pottery", ForgePotteryTags.save(model));
        for (int x = -10; x < 10; x++) for (int y = 80; y < 90; y++) {
            BlockPos pos = new BlockPos(x, y, 0);
            level.setBlockState(pos, PrimalPotteryForge.POT.getDefaultState());
            PrimalPotteryForge.POT.onBlockPlacedBy(level, pos, level.getBlockState(pos), null, stack);
        }
    }

    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent event) throws Exception {
        if (!placed || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null) return;
        if (referenceStarted != 0) {
            if (mc.player.posX > 39 && System.nanoTime() - referenceStarted > 4_000_000_000L) {
                screenshot(mc, "reference.png");
                mc.shutdown();
            }
            return;
        }
        if (mc.player.posZ > -18) return;
        long now = System.nanoTime();
        if (firstFrame == 0) {
            for (int x = -10; x < 10; x++) for (int y = 80; y < 90; y++) {
                if (!(mc.world.getTileEntity(new BlockPos(x,y,0)) instanceof PaintedPotEntity)) return;
            }
            firstFrame = previousFrame = now;
            return;
        }
        if (now - firstFrame > 5_000_000_000L) frames.add(now - previousFrame);
        previousFrame = now;
        if (now - firstFrame < 17_000_000_000L) return;
        Collections.sort(frames);
        String report = String.format(Locale.ROOT, "200 checkerboard pots, %d frames, p50 %.2f ms, p95 %.2f ms (30 FPS cap)",
                frames.size(), frames.get(frames.size() / 2) / 1e6, frames.get(frames.size() * 95 / 100) / 1e6);
        screenshot(mc, "pots.png");
        Files.write(Paths.get("display-check.txt"), Collections.singletonList(report));
        referenceStarted = now;
        showReference(mc);
    }

    private static void showReference(Minecraft mc) {
        mc.gameSettings.hideGUI = false;
        net.minecraft.server.MinecraftServer server = mc.getIntegratedServer();
        server.addScheduledTask(() -> {
            WorldServer level = server.getWorld(0);
            level.setBlockState(new BlockPos(40, 79, -2), Blocks.STONE.getDefaultState());
            level.setBlockState(new BlockPos(40, 80, 0), Blocks.STONE.getDefaultState());
            level.setBlockState(new BlockPos(40, 81, 0), PrimalPotteryForge.POT.getDefaultState());
            net.minecraft.entity.player.EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(PrimalPotteryForge.POT));
            player.inventoryContainer.detectAndSendChanges();
            player.connection.setPlayerLocation(40.5, 80, -1.5, 0, 15);
        });
    }

    private static void screenshot(Minecraft mc, String name) throws Exception {
        ScreenShotHelper.saveScreenshot(new File("."), name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    }
}
