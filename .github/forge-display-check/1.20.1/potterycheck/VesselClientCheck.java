package potterycheck;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.MinecraftServer;
import net.modcrafters.minecraft.primalpottery.forge.VesselData;
import net.modcrafters.minecraft.primalpottery.forge.VesselInteractions;
import net.modcrafters.minecraft.primalpottery.forge.client.VesselScreen;
import net.modcrafters.minecraft.primalpottery.forge.client.VesselModels;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

final class VesselClientCheck {
    private enum Step { EQUIP, OPEN, CLOSE_LID, REMOVE_LID, VERIFY, DONE }
    private static Step step = Step.EQUIP;
    private static int ticks;
    private static Future<?> setup;
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    static boolean tick(Minecraft client) throws Exception {
        if (step == Step.DONE) return true;
        if (++ticks > 200) throw new AssertionError("Vessel client timed out at " + step);
        if (setup != null && !setup.isDone()) return false;
        if (setup != null) setup.get();
        MinecraftServer server = client.getSingleplayerServer();
        ItemStack held = client.player.getItemInHand(HAND);
        switch (step) {
            case EQUIP:
                List<BakedQuad> empty = Collections.emptyList();
                List<BakedQuad> water = VesselModels.append(empty, VesselGameplay.water, PotteryLayout.CENTER);
                List<BakedQuad> tree = VesselModels.append(empty, VesselGameplay.planter, PotteryLayout.CENTER);
                if (water.isEmpty() || tree.size() <= water.size() || tree != VesselModels.append(empty, VesselGameplay.planter, PotteryLayout.CENTER)) {
                    throw new AssertionError("Missing or uncached planter/fluid mesh");
                }
                setup = server.submit(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                    player.setItemInHand(HAND, VesselGameplay.water.copy());
                    player.inventoryMenu.broadcastChanges();
                });
                break;
            case OPEN:
                if (VesselData.amount(held) <= 0) return false;
                VesselInteractions.useHeld(client.player, HAND);
                break;
            case CLOSE_LID:
                if (!(client.screen instanceof VesselScreen)) return false;
                click((VesselScreen) client.screen);
                break;
            case REMOVE_LID:
                if (!VesselData.lid(held)) return false;
                DisplayCheck.screenshot(client, "vessel-lid.png");
                if (VesselModels.append(Collections.emptyList(), held, PotteryLayout.CENTER).isEmpty()) throw new AssertionError("Missing lid mesh");
                click((VesselScreen) client.screen);
                break;
            case VERIFY:
                if (VesselData.lid(held)) return false;
                client.setScreen(null);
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
