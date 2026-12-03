package net.modcrafters.minecraft.primalpottery.forge;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PaintChannel {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("primalpottery","paint"), () -> "1", "1"::equals, "1"::equals);
    private record Stroke(int window, int action) {}
    private record Stamp(BlockPos pos, int item, String pattern) {}
    static void register() {
        CHANNEL.registerMessage(0, Stroke.class, (m,b) -> { b.writeVarInt(m.window); b.writeVarInt(m.action); },
                b -> new Stroke(b.readVarInt(), b.readVarInt()), (m,ctx) -> {
                    var player = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> {
                        if (player.containerMenu instanceof PaintingMenu menu && menu.containerId == m.window) menu.apply(player, m.action);
                    });
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Stamp.class, (m,b) -> { b.writeBlockPos(m.pos); b.writeVarInt(m.item); b.writeUtf(m.pattern, 256); },
                b -> new Stamp(b.readBlockPos(), b.readVarInt(), b.readUtf(256)), (m,ctx) -> {
                    var player = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> PaintingTableBlock.stamp(player, m.pos, m.item, m.pattern));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    public static void stroke(int window, int action) { CHANNEL.sendToServer(new Stroke(window, action)); }
    public static void stamp(BlockPos pos, int item, String pattern) { CHANNEL.sendToServer(new Stamp(pos, item, pattern)); }
}
