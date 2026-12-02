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
import net.modcrafters.minecraft.primalpottery.forge.ForgePotteryTags;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Dist.CLIENT)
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
        Minecraft mc = Minecraft.getInstance();
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            opening = true;
            mc.options.framerateLimit().set(30);
            mc.options.pauseOnLostFocus = false;
            LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(42L, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
            return;
        }
        if (mc.player == null || mc.level == null || ++ticks < 40) return;
        if (!placed) {
            placed = true;
            mc.options.hideGui = true;
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                install(server.overworld());
                server.getPlayerList().getPlayers().get(0).connection.teleport(.5, 85, -18.5, 0, 5);
            });
        }
    }

    private static void install(ServerLevel level) {
        BlockPos platform = new BlockPos(0, 84, -19);
        level.setBlockAndUpdate(platform, Blocks.STONE.defaultBlockState());
        StringBuilder pixels = new StringBuilder(256);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) pixels.append((x + y) % 2 == 0 ? 'A' : 'O');
        Pottery model = Pottery.jug().withPaint(FacePaint.read(pixels.toString()));
        var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("primalpottery", "pottery"));
        ItemStack stack = new ItemStack(block);
        stack.addTagElement("pottery", ForgePotteryTags.save(model));
        for (int x = -10; x < 10; x++) for (int y = 80; y < 90; y++) {
            BlockPos pos = new BlockPos(x, y, 0);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            block.setPlacedBy(level, pos, block.defaultBlockState(), null, stack);
        }
    }

    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent event) throws Exception {
        if (!placed || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (referenceStarted != 0) {
            if (mc.player.getX() > 39 && System.nanoTime() - referenceStarted > 4_000_000_000L) {
                screenshot(mc, "reference.png");
                mc.stop();
            }
            return;
        }
        if (mc.player.getZ() > -18) return;
        long now = System.nanoTime();
        if (firstFrame == 0) {
            for (int x = -10; x < 10; x++) for (int y = 80; y < 90; y++) {
                if (!(mc.level.getBlockEntity(new BlockPos(x,y,0)) instanceof PaintedPotEntity)) return;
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
        mc.options.hideGui = false;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("primalpottery", "pottery"));
            level.setBlockAndUpdate(new BlockPos(40, 79, -2), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(40, 80, 0), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(40, 81, 0), block.defaultBlockState());
            var player = server.getPlayerList().getPlayers().get(0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(block));
            player.inventoryMenu.broadcastChanges();
            player.connection.teleport(40.5, 80, -1.5, 0, 15);
        });
    }

    private static void screenshot(Minecraft mc, String name) throws Exception {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) { image.writeToFile(new File(name)); }
    }
}
