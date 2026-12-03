package potterycheck;

import java.util.concurrent.Future;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.forge.WheelEntity;

final class WheelClientCheck {
    private enum Phase { START, SHAPE, CAPTURE, FIRE, DONE }
    private volatile Phase phase = Phase.START;
    private Future<?> pending;
    private WheelGameplay gameplay;
    private int ticks;

    boolean tick(Minecraft client) throws Exception {
        if (pending != null) {
            if (!pending.isDone()) return false;
            pending.get();
        }
        if (phase == Phase.DONE) return true;
        if (++ticks > 1200) throw new AssertionError("Wheel timed out at " + phase);
        var server = client.getSingleplayerServer();
        if (phase == Phase.CAPTURE) {
            var tile = client.level.getBlockEntity(WheelGameplay.BASE);
            if (!(tile instanceof WheelEntity) || ((WheelEntity) tile).clay.worked() != 100) return false;
            DisplayCheck.screenshot(client, "wheel.png");
            phase = Phase.FIRE;
            pending = server.submit(() -> gameplay.fire());
        } else {
            pending = server.submit(() -> {
                switch (phase) {
                    case START:
                        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                        gameplay = new WheelGameplay(server.overworld(), player,
                                ForgeStackProfiles.INSTANCE.read(player.getOffhandItem()));
                        gameplay.start();
                        phase = Phase.SHAPE;
                        break;
                    case SHAPE:
                        if (gameplay.finished()) phase = Phase.CAPTURE;
                        break;
                    case FIRE:
                        if (gameplay.fired()) {
                            gameplay.verify();
                            PlacementGameplay.verify(server.overworld(), server.getPlayerList().getPlayers().get(0));
                            VesselGameplay.verify(server.overworld(), server.getPlayerList().getPlayers().get(0));
                            phase = Phase.DONE;
                        }
                        break;
                    default: throw new AssertionError(phase);
                }
            });
        }
        return false;
    }
}
