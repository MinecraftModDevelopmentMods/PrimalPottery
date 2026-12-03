package potterycheck;

import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameType;
import net.modcrafters.minecraft.primalpottery.legacy.*;
import net.modcrafters.minecraft.primalpottery.legacy.client.VesselScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Click the exposed support beside the vessel left by the selective harvest check. */
final class PlacementClientCheck {
    private enum Step { SETUP, PLACE, CLICK, CHECK_OCCUPIED, OPEN_LID, DONE }
    private static final BlockPos SITE = PlacementGameplay.SITE;
    private Step step = Step.SETUP;
    private Future<?> task;
    private GameType previousMode;
    private int ticks;

    boolean tick(Minecraft client) throws Exception {
        if (task != null && !task.isDone()) return false;
        if (task != null) { task.get(); task = null; }
        if (step == Step.DONE) return true;
        if (++ticks > 200) throw new AssertionError("Shared placement timed out at " + step);
        MinecraftServer server = client.getIntegratedServer();
        ItemStack held = client.player.getHeldItemMainhand();
        PaintedPotEntity pots = (PaintedPotEntity) client.world.getTileEntity(SITE);
        switch (step) {
            case SETUP:
                task = server.addScheduledTask(() -> {
                    EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
                    previousMode = player.interactionManager.getGameType();
                    player.setGameType(GameType.SURVIVAL);
                    player.connection.setPlayerLocation(SITE.getX() + .5, SITE.getY(), SITE.getZ() - 1.5, 0, 30);
                    ItemStack pair = new ItemStack(PrimalPotteryForge.POT, 2);
                    ForgeStackProfiles.INSTANCE.write(pair, Pottery.jug().withHeight(14));
                    player.setHeldItem(EnumHand.MAIN_HAND, pair);
                    player.setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
                    player.inventoryContainer.detectAndSendChanges();
                });
                break;
            case PLACE:
                if (pots == null || pots.layout().count() != 1 || held.getCount() != 2
                        || !PaintingRegistration.isPot(held) || client.playerController.isInCreativeMode()) return false;
                // Let the server process the teleport acknowledgement before the placement packet.
                if (client.player.getDistanceSq(SITE) > 9) return false;
                task = server.addScheduledTask(() -> {});
                break;
            case CLICK:
                if (click(client, SITE.down(), 1) != EnumActionResult.SUCCESS) throw new AssertionError("Second pot rejected on support");
                break;
            case CHECK_OCCUPIED:
                if (pots == null || pots.layout().at(1) == null || held.getCount() != 1) return false;
                if (pots.layout().count() != 2 || pots.layout().at(0) == null) throw new AssertionError("Lost first pot");
                if (click(client, SITE, .25) != EnumActionResult.FAIL) throw new AssertionError("Replaced occupied pot");
                // Vanilla retries a failed block click as item-in-air use with the same crosshair hit.
                RayTraceResult previous = client.objectMouseOver;
                try {
                    client.objectMouseOver = new RayTraceResult(hit(SITE, .25), EnumFacing.UP, SITE);
                    client.playerController.processRightClick(client.player, client.world, EnumHand.MAIN_HAND);
                    if (client.currentScreen != null) throw new AssertionError("Blocked placement opened a screen");
                } finally { client.objectMouseOver = previous; }
                task = server.addScheduledTask(() -> {
                    EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
                    player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventoryContainer.detectAndSendChanges();
                });
                break;
            case OPEN_LID:
                if (!held.isEmpty()) return false;
                click(client, SITE, .25);
                if (!(client.currentScreen instanceof VesselScreen)) throw new AssertionError("Empty-hand lid did not open");
                client.displayGuiScreen(null);
                task = server.addScheduledTask(() -> server.getPlayerList().getPlayers().get(0).setGameType(previousMode));
                System.out.println("POTTERY VERIFIED shared placement: two corners, survival cost, occupied slot and empty-hand lid");
                break;
            default: throw new AssertionError(step);
        }
        step = Step.values()[step.ordinal() + 1];
        return false;
    }

    private static Vec3d hit(BlockPos pos, double y) { return new Vec3d(pos).addVector(.75, y, .25); }
    private static EnumActionResult click(Minecraft client, BlockPos pos, double y) {
        return client.playerController.processRightClickBlock(client.player, client.world, pos, EnumFacing.UP, hit(pos, y), EnumHand.MAIN_HAND);
    }
}
