package potterycheck;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.server.MinecraftServer;
import net.modcrafters.minecraft.primalpottery.legacy.VesselData;
import net.modcrafters.minecraft.primalpottery.legacy.client.VesselScreen;
import net.modcrafters.minecraft.primalpottery.legacy.client.VesselModels;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

final class VesselClientCheck {
    private enum Step { EQUIP, OPEN, CLOSE_LID, REMOVE_LID, VERIFY, DONE }
    private static Step step = Step.EQUIP;
    private static int ticks;
    private static Future<?> setup;
    private static final EnumHand HAND = EnumHand.MAIN_HAND;

    static boolean tick(Minecraft client) throws Exception {
        if (step == Step.DONE) return true;
        if (++ticks > 200) throw new AssertionError("Vessel client timed out at " + step);
        if (setup != null && !setup.isDone()) return false;
        if (setup != null) setup.get();
        MinecraftServer server = client.getIntegratedServer();
        ItemStack held = client.player.getHeldItem(HAND);
        switch (step) {
            case EQUIP:
                List<BakedQuad> empty = Collections.emptyList();
                List<BakedQuad> water = VesselModels.append(empty, VesselGameplay.water, PotteryLayout.CENTER);
                List<BakedQuad> tree = VesselModels.append(empty, VesselGameplay.planter, PotteryLayout.CENTER);
                if (water.isEmpty() || tree.size() <= water.size() || tree != VesselModels.append(empty, VesselGameplay.planter, PotteryLayout.CENTER)) {
                    throw new AssertionError("Missing or uncached planter/fluid mesh");
                }
                setup = server.addScheduledTask(() -> {
                    EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
                    player.setHeldItem(HAND, VesselGameplay.water.copy());
                    player.inventoryContainer.detectAndSendChanges();
                });
                break;
            case OPEN:
                if (VesselData.amount(held) <= 0) return false;
                client.player.rotationPitch = -90;
                client.entityRenderer.getMouseOver(1);
                client.playerController.processRightClick(client.player, client.world, HAND);
                break;
            case CLOSE_LID:
                if (!(client.currentScreen instanceof VesselScreen)) return false;
                click((VesselScreen) client.currentScreen);
                break;
            case REMOVE_LID:
                if (!VesselData.lid(held)) return false;
                DisplayCheck.screenshot(client, "vessel-lid.png");
                if (VesselModels.append(Collections.emptyList(), held, PotteryLayout.CENTER).isEmpty()) throw new AssertionError("Missing lid mesh");
                click((VesselScreen) client.currentScreen);
                break;
            case VERIFY:
                if (VesselData.lid(held)) return false;
                client.displayGuiScreen(null);
                System.out.println("POTTERY VERIFIED vessel client: fluid/planter geometry, lid preview, equip and remove through network");
                break;
            default: throw new AssertionError(step);
        }
        step = Step.values()[step.ordinal() + 1];
        return false;
    }

    private static void click(VesselScreen screen) throws Exception {
        int x = screen.width / 2;
        int y = (screen.height - 172) / 2 + 152;
        screen.mouseClicked(x, y, 0);
    }
}
