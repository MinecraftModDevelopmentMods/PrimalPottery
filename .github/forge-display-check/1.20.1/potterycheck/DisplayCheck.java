package potterycheck;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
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
// Runs only in the disposable display-check world.
public final class DisplayCheck {
    private static final Pottery CHECKER = checkerboardJug();
    private static final ForgeTemplateCheck templates = new ForgeTemplateCheck();
    private static final PaintingClientCheck painting = new PaintingClientCheck();
    private static final WheelClientCheck wheel = new WheelClientCheck();
    private static boolean opening;
    private static boolean placed;
    private static int ticks;
    private static long firstFrame;
    private static long previousFrame;
    private static long referenceStarted;
    private static CompletableFuture<Void> reload;
    private static final FrameReport frames = new FrameReport();
    private static final String WORLD = "painted-pot-display";

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) throws Exception {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            new ForgeStackProfileCheck().verifySavedProfiles();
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
        if (!templates.tick() || !wheel.tick(mc) || !VesselClientCheck.tick(mc) || !painting.tick(mc) || !DiningClientCheck.tick(mc)) return;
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

    private static Pottery checkerboardJug() {
        StringBuilder pixels = new StringBuilder(256);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) pixels.append((x + y) % 2 == 0 ? 'A' : 'O');
        return Pottery.jug().withPaint(FacePaint.read(pixels.toString()));
    }

    private static void install(ServerLevel level) {
        BlockPos platform = new BlockPos(0, 84, -19);
        level.setBlockAndUpdate(platform, Blocks.STONE.defaultBlockState());
        var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("primalpottery", "pottery"));
        ItemStack stack = new ItemStack(block);
        stack.addTagElement("pottery", ForgePotteryTags.save(CHECKER));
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
        if (reload != null) {
            if (!reload.isDone() || mc.getOverlay() != null || mc.player.getX() < 39) return;
            reload.join();
            if (referenceStarted == 0) referenceStarted = System.nanoTime();
            if (System.nanoTime() - referenceStarted > 4_000_000_000L) {
                screenshot(mc, "reference.png");
                PotteryRenderCheck.verify(mc);
                mc.stop();
            }
            return;
        }
        if (mc.player.getZ() > -18) return;
        long now = System.nanoTime();
        if (firstFrame == 0) {
            for (int x = -10; x < 10; x++) for (int y = 80; y < 90; y++) {
                if (!(mc.level.getBlockEntity(new BlockPos(x, y, 0)) instanceof PaintedPotEntity entity)) return;
                Pottery pot = entity.getModelData().get(PaintedPotEntity.PROFILE);
                if (pot == null || !pot.paint().equals(CHECKER.paint())) return;
            }
            if (FrameReport.UNCAPPED) {
                mc.options.enableVsync().set(false);
                mc.options.framerateLimit().set(260);
            }
            firstFrame = previousFrame = now;
            return;
        }
        if (now - firstFrame > 5_000_000_000L) {
            TerrainTiming.measuring = true;
            frames.sample(now - previousFrame);
        }
        previousFrame = now;
        if (now - firstFrame < 17_000_000_000L) return;
        if (FrameReport.UNCAPPED) {
            mc.options.framerateLimit().set(30);
            mc.options.enableVsync().set(true);
        }
        String report = frames.summary(org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER));
        screenshot(mc, "pots.png");
        Files.write(Paths.get("display-check.txt"), List.of(report, TerrainTiming.report(), geometryReport(mc)));
        verifyFullSheet(mc);
        showReference(mc);
        reload = mc.reloadResourcePacks();
    }

    private static String geometryReport(Minecraft mc) {
        var quads = modelQuads(mc, CHECKER);
        long overlays = quads.stream().filter(DisplayCheck::usesPaintSheet).count();
        if (overlays == 0) throw new AssertionError("Checkerboard used fallback geometry");
        return quads.size() * 200 + " terrain quads for 200 pots (" + overlays + " paint quads per pot)";
    }

    private static void verifyFullSheet(Minecraft mc) {
        // Fill a sheet with distinct one-pixel designs. A full sheet must keep already-visible pots valid.
        List<BakedQuad> last = List.of();
        for (int cell = 0; cell < FacePaint.CELLS; cell++) {
            last = modelQuads(mc, CHECKER.withPaint(FacePaint.EMPTY.with(cell, 1)));
        }
        if (last.stream().anyMatch(DisplayCheck::usesPaintSheet)
                || last.stream().noneMatch(q -> q.getSprite().contents().name().getPath().equals("block/pottery_inks"))
                || modelQuads(mc, CHECKER).stream().noneMatch(DisplayCheck::usesPaintSheet)) {
            throw new AssertionError("Paint sheet overflow lost a design");
        }
    }

    private static boolean usesPaintSheet(BakedQuad quad) {
        return quad.getSprite().contents().name().getPath().equals("block/paint_sheet");
    }

    private static List<BakedQuad> modelQuads(Minecraft mc, Pottery pot) {
        var state = mc.level.getBlockState(new BlockPos(0, 85, 0));
        var model = mc.getBlockRenderer().getBlockModel(state);
        var data = ModelData.builder().with(PaintedPotEntity.PROFILE, pot).build();
        return model.getQuads(state, null, RandomSource.create(0), data, null);
    }

    private static void showReference(Minecraft mc) {
        mc.options.hideGui = false;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerLevel level = server.overworld();
            var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("primalpottery", "pottery"));
            level.setBlockAndUpdate(new BlockPos(40, 79, -3), Blocks.STONE.defaultBlockState());
            for (int x = 38; x <= 42; x++) {
                for (int y = 80; y <= 84; y++) level.setBlockAndUpdate(new BlockPos(x, y, 1), Blocks.OAK_PLANKS.defaultBlockState());
            }
            ItemStack planter = VesselGameplay.planter.copy();
            Pottery vase = new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(5, 8, 6), new PotteryDisc(6, 13, 11),
                    new PotteryDisc(7, 15, 13), new PotteryDisc(7, 10, 8), new PotteryDisc(2, 10)));
            ForgeStackProfiles.INSTANCE.write(planter, vase);
            ItemStack dyed = new ItemStack(block);
            ForgeStackProfiles.INSTANCE.write(dyed, vase);
            dyed.getOrCreateTag().putString("dye", "magenta");
            ItemStack checker = new ItemStack(block);
            checker.addTagElement("pottery", ForgePotteryTags.save(CHECKER));
            var display = List.of(checker, planter, dyed);
            for (int i = 0; i < display.size(); i++) {
                BlockPos pos = new BlockPos(39 + i, 81, 0);
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos, block.defaultBlockState());
                block.setPlacedBy(level, pos, block.defaultBlockState(), null, display.get(i));
            }
            var player = server.getPlayerList().getPlayers().get(0);
            ItemStack raw = new ItemStack(PrimalPotteryForge.RAW.get());
            ForgeStackProfiles.INSTANCE.write(raw, new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(2, 16))));
            ItemStack closed = VesselGameplay.water.copy();
            closed.getOrCreateTag().putBoolean("lid", true);
            player.getInventory().clearContent();
            player.getInventory().setItem(2, raw);
            player.getInventory().setItem(3, dyed);
            player.getInventory().setItem(4, planter);
            player.getInventory().setItem(5, checker);
            player.getInventory().setItem(6, closed);
            player.inventoryMenu.broadcastChanges();
            player.connection.teleport(40.5, 80, -2.5, 0, -6);
        });
    }

    static void screenshot(Minecraft mc, String name) throws Exception {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) { image.writeToFile(new File(name)); }
    }
}
