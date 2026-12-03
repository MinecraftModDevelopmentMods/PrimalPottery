package potterycheck;

import java.util.concurrent.Future;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.client.Minecraft;
import net.modcrafters.minecraft.primalpottery.legacy.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.legacy.WheelEntity;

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
        net.minecraft.server.MinecraftServer server = client.getIntegratedServer();
        if (phase == Phase.CAPTURE) {
            net.minecraft.tileentity.TileEntity tile = client.world.getTileEntity(WheelGameplay.BASE);
            if (!(tile instanceof WheelEntity) || ((WheelEntity) tile).clay.worked() != 100) return false;
            DisplayCheck.screenshot(client, "wheel.png");
            phase = Phase.FIRE;
            pending = server.addScheduledTask(() -> gameplay.fire());
        } else {
            pending = server.addScheduledTask(() -> {
                switch (phase) {
                    case START:
                        EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
                        gameplay = new WheelGameplay(server.getWorld(0), player,
                                ForgeStackProfiles.INSTANCE.read(player.getHeldItemOffhand()));
                        gameplay.start();
                        phase = Phase.SHAPE;
                        break;
                    case SHAPE:
                        if (gameplay.finished()) phase = Phase.CAPTURE;
                        break;
                    case FIRE:
                        if (gameplay.fired()) {
                            gameplay.verify();
                            PlacementGameplay.verify(server.getWorld(0), server.getPlayerList().getPlayers().get(0));
                            VesselGameplay.verify(server.getWorld(0), server.getPlayerList().getPlayers().get(0));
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
